package org.example.teamplan.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.example.teamplan.dto.AuthResponse;
import org.example.teamplan.dto.FieldErrorResponse;
import org.example.teamplan.dto.LoginRequest;
import org.example.teamplan.dto.PasswordChangeRequest;
import org.example.teamplan.dto.SignupRequest;
import org.example.teamplan.entity.LoginLockout;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.LoginLockoutRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

/** 가입(A1)과 로그인(A2). 비밀번호와 해시는 로그·응답·예외 메시지에 담지 않는다. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_NAME_LENGTH = 20;          // P2
    private static final int MIN_PASSWORD_LENGTH = 8;       // P1
    private static final int MAX_PASSWORD_BYTES = 72;       // P1, 결정 17
    private static final int MAX_FAILURES = 5;              // P9
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final LoginLockoutRepository loginLockoutRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    /** 가입하지 않은 이메일도 같은 시간이 걸리게 비교하는 더미 해시. 처음 쓸 때 만든다. */
    private volatile String dummyHash;

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        List<FieldErrorResponse> fieldErrors = new ArrayList<>();
        String name = request.getName();
        if (name.codePointCount(0, name.length()) > MAX_NAME_LENGTH) {
            fieldErrors.add(new FieldErrorResponse("name", "이름은 1~20자로 입력해 주세요."));
        }
        String password = request.getPassword();
        String passwordError = passwordError(password);
        if (passwordError != null) {
            fieldErrors.add(new FieldErrorResponse("password", passwordError));
        }
        if (!fieldErrors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", fieldErrors, null);
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "EMAIL_TAKEN");
        }
        User user = new User(name, request.getEmail(), passwordEncoder.encode(password), Instant.now());
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // 같은 이메일의 가입 요청이 동시에 들어온 경우
            throw new ResponseStatusException(HttpStatus.CONFLICT, "EMAIL_TAKEN");
        }
        return toAuthResponse(user);
    }

    /** 실패 횟수는 401·429로 끝나도 저장되어야 하므로 그 예외로는 되돌리지 않는다. */
    @Transactional(dontRollbackOn = ResponseStatusException.class)
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail();
        Instant now = Instant.now();

        LoginLockout lockout = lockAttempts(email, now);

        User user = userRepository.findByEmail(email);
        if (!matches(request.getPassword(), user)) {
            recordFailure(lockout, now);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        }

        loginLockoutRepository.delete(lockout);
        return toAuthResponse(user);
    }

    /**
     * 비밀번호 변경(A8). 현재 비밀번호 오입력은 로그인 잠금과 횟수를 함께 센다(결정 21).
     * 바꾸면 이전 토큰이 모두 거부되므로 지금 기기에 새 토큰을 준다.
     */
    @Transactional(dontRollbackOn = ResponseStatusException.class)
    public AuthResponse changePassword(Long userId, PasswordChangeRequest request) {
        User user = userRepository.findById(userId).orElseThrow();
        Instant now = Instant.now();
        LoginLockout lockout = lockAttempts(user.getEmail(), now);

        if (!matches(request.getCurrentPassword(), user)) {
            recordFailure(lockout, now);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_MISMATCH");
        }
        String passwordError = passwordError(request.getNewPassword());
        if (passwordError != null) {
            List<FieldErrorResponse> fieldErrors = new ArrayList<>();
            fieldErrors.add(new FieldErrorResponse("newPassword", passwordError));
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", fieldErrors, null);
        }

        user.changePassword(passwordEncoder.encode(request.getNewPassword()), now);
        loginLockoutRepository.delete(lockout);
        return toAuthResponse(user);
    }

    /** 이메일의 실패 기록을 잠그고, 잠금 중이면 429로 끝낸다. */
    private LoginLockout lockAttempts(String email, Instant now) {
        loginLockoutRepository.insertOrLock(email, now);
        LoginLockout lockout = loginLockoutRepository.findByEmail(email);

        // 잠금 중이면 비밀번호를 확인하지 않는다
        if (lockout.getLockedUntil() != null && lockout.getLockedUntil().isAfter(now)) {
            long seconds = Math.max(1, Duration.between(now, lockout.getLockedUntil()).toSeconds());
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", null, seconds);
        }
        // 잠금이 끝났거나 마지막 실패가 15분보다 오래되면 처음부터 센다
        if (lockout.getLockedUntil() != null || lockout.getLastFailedAt().isBefore(now.minus(LOCK_DURATION))) {
            lockout.reset();
        }
        return lockout;
    }

    private void recordFailure(LoginLockout lockout, Instant now) {
        lockout.recordFailure(now);
        if (lockout.getFailCount() >= MAX_FAILURES) {
            lockout.lockUntil(now.plus(LOCK_DURATION));
        }
    }

    /** 규칙(P1)에 맞으면 null */
    private String passwordError(String password) {
        if (password.codePointCount(0, password.length()) < MIN_PASSWORD_LENGTH) {
            return "비밀번호는 8자 이상이어야 합니다.";
        }
        if (isTooLong(password)) {
            return "비밀번호가 너무 깁니다. 영문·숫자는 72자, 한글은 24자까지입니다.";
        }
        return null;
    }

    private boolean matches(String password, User user) {
        // 72바이트를 넘는 입력은 형식 오류로 알리지 않고 일반 실패로 처리한다
        boolean tooLong = isTooLong(password);
        String candidate = tooLong ? "" : password;
        // 회원이 없거나 BCrypt 형식이 아닌 값(샘플 회원의 '!no-login')은 더미 해시와 비교한다
        if (user == null || !user.getPasswordHash().startsWith("$2")) {
            passwordEncoder.matches(candidate, dummyHash());
            return false;
        }
        boolean matched = passwordEncoder.matches(candidate, user.getPasswordHash());
        return matched && !tooLong;
    }

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
        }
        return dummyHash;
    }

    private boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(user.getId(), user.getName(), user.getEmail(),
                tokenService.issue(user.getId()), "Bearer", tokenService.getExpiresIn().toSeconds());
    }
}
