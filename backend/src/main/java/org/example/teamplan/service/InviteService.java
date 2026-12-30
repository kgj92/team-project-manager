package org.example.teamplan.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.example.teamplan.dto.InviteCheckResponse;
import org.example.teamplan.dto.JoinByCodeRequest;
import org.example.teamplan.dto.JoinResponse;
import org.example.teamplan.entity.AttemptLog;
import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.Team;
import org.example.teamplan.repository.AttemptLogRepository;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

/** 초대 링크 확인과 링크·코드 참여 (api-spec A14~A16). 잠금 순서는 회원 → 팀이다. */
@Service
@RequiredArgsConstructor
public class InviteService {

    private static final int MAX_MEMBERS_PER_TEAM = 30;          // policies 5장
    private static final int MAX_CODE_FAILURES = 10;             // P9
    private static final Duration CODE_FAILURE_WINDOW = Duration.ofHours(1);
    private static final String CODE_FAIL = "INVITE_CODE_FAIL";
    private static final int MAX_CODE_INPUT = 64;

    private final TeamRepository teamRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final AttemptLogRepository attemptLogRepository;

    public InviteCheckResponse check(String token) {
        Team team = teamRepository.findByInviteToken(token);
        if (team == null) {
            throw invalidInvite();
        }
        return new InviteCheckResponse(true, team.getName());
    }

    @Transactional
    public JoinResponse joinByToken(Long userId, String token) {
        userRepository.findForUpdateById(userId);
        Team team = teamRepository.findForUpdateByInviteToken(token);
        if (team == null) {
            throw invalidInvite();
        }
        return join(team, userId);
    }

    /** 실패 기록은 404로 끝나도 저장되어야 하므로 그 예외로는 되돌리지 않는다. */
    @Transactional(dontRollbackOn = ResponseStatusException.class)
    public JoinResponse joinByCode(Long userId, JoinByCodeRequest request) {
        String code = request.getCode().strip().toUpperCase(Locale.ROOT);
        Instant now = Instant.now();

        // 잠금을 먼저 잡고 읽어야 뒤의 횟수·인원 확인이 최신 값을 본다
        userRepository.findForUpdateById(userId);
        Team team = null;
        if (code.length() <= MAX_CODE_INPUT) {
            team = teamRepository.findForUpdateByInviteCode(code);
        }

        String key = String.valueOf(userId);
        long failures = attemptLogRepository.countByAttemptTypeAndAttemptKeyAndCreatedAtAfter(
                CODE_FAIL, key, now.minus(CODE_FAILURE_WINDOW));
        if (failures >= MAX_CODE_FAILURES) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", null, null);
        }
        if (team == null) {
            attemptLogRepository.save(new AttemptLog(CODE_FAIL, key, now));
            throw invalidInvite();
        }
        return join(team, userId);
    }

    private JoinResponse join(Team team, Long userId) {
        if (membershipRepository.findByTeamIdAndUserId(team.getId(), userId) != null) {
            return new JoinResponse(team.getId(), true);
        }
        if (membershipRepository.countByTeamId(team.getId()) >= MAX_MEMBERS_PER_TEAM) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "TEAM_FULL");
        }
        if (membershipRepository.countByUserId(userId) >= TeamService.MAX_TEAMS_PER_USER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "TEAM_LIMIT_REACHED");
        }
        membershipRepository.save(new Membership(null, team.getId(), userId, Instant.now()));
        return new JoinResponse(team.getId(), false);
    }

    private ResponseStatusException invalidInvite() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "INVITE_INVALID");
    }
}
