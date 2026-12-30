package org.example.teamplan.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import org.example.teamplan.dto.FieldErrorResponse;
import org.example.teamplan.dto.MessageResponse;
import org.example.teamplan.dto.PasswordResetConfirmRequest;
import org.example.teamplan.dto.PasswordResetRequest;
import org.example.teamplan.entity.AttemptLog;
import org.example.teamplan.entity.PasswordResetToken;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.AttemptLogRepository;
import org.example.teamplan.repository.LoginLockoutRepository;
import org.example.teamplan.repository.PasswordResetTokenRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

/** 비밀번호 재설정 요청(A4)과 완료(A5). */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final String RESET_REQUEST = "RESET_REQUEST";
    private static final int MAX_REQUESTS = 3;                              // P9
    private static final Duration REQUEST_WINDOW = Duration.ofHours(1);
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);     // P3
    private static final int TOKEN_BYTES = 32;

    private final UserRepository userRepository;
    private final AttemptLogRepository attemptLogRepository;
    private final LoginLockoutRepository loginLockoutRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final SecureRandom random = new SecureRandom();

    /** 가입 여부와 관계없이 같은 응답을 준다 (P5). */
    @Transactional
    public MessageResponse request(PasswordResetRequest request) {
        String email = request.getEmail();
        Instant now = Instant.now();

        // 같은 이메일의 병렬 요청이 횟수 제한을 넘지 못하게 이메일별 행 잠금을 빌려 쓴다. 실패 횟수는 바꾸지 않는다.
        loginLockoutRepository.insertOrLock(email, now);

        attemptLogRepository.deleteByAttemptTypeAndAttemptKeyAndCreatedAtBefore(
                RESET_REQUEST, email, now.minus(REQUEST_WINDOW));
        long count = attemptLogRepository.countByAttemptTypeAndAttemptKeyAndCreatedAtAfter(
                RESET_REQUEST, email, now.minus(REQUEST_WINDOW));
        if (count >= MAX_REQUESTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                    "재설정 메일 요청이 많습니다. 1시간 뒤에 다시 시도해 주세요.");
        }
        attemptLogRepository.save(new AttemptLog(RESET_REQUEST, email, now));

        User user = userRepository.findByEmail(email);
        if (user != null) {
            byte[] bytes = new byte[TOKEN_BYTES];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            tokenRepository.save(new PasswordResetToken(user.getId(), hash(token), now.plus(TOKEN_LIFETIME), now));
            mailService.sendPasswordReset(email, token);
        }
        return new MessageResponse("입력한 이메일로 안내 메일을 보냈습니다. 메일이 오지 않으면 이메일 주소를 확인해 주세요.");
    }

    @Transactional
    public MessageResponse confirm(PasswordResetConfirmRequest request) {
        Instant now = Instant.now();
        PasswordResetToken token = tokenRepository.findForUpdateByTokenHash(hash(request.getToken()));
        if (token == null || token.getUsedAt() != null || !token.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RESET_TOKEN_INVALID");
        }

        String password = request.getNewPassword();
        if (password.codePointCount(0, password.length()) < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            List<FieldErrorResponse> fieldErrors = new ArrayList<>();
            fieldErrors.add(new FieldErrorResponse("newPassword",
                    "비밀번호는 8자 이상이고 영문·숫자 72자, 한글 24자 이하여야 합니다."));
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", fieldErrors, null);
        }

        // 비밀번호를 바꾸면 이전에 발급한 액세스 토큰은 모두 거부된다
        User user = userRepository.findById(token.getUserId()).orElseThrow();
        user.changePassword(passwordEncoder.encode(password), now);
        for (PasswordResetToken unused : tokenRepository.findByUserIdAndUsedAtIsNull(user.getId())) {
            unused.use(now);
        }
        return new MessageResponse("비밀번호를 바꿨습니다. 새 비밀번호로 로그인해 주세요.");
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
