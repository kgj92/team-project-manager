package org.example.teamplan.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.example.teamplan.dto.FieldErrorResponse;
import org.example.teamplan.dto.InviteResponse;
import org.example.teamplan.dto.MemberRole;
import org.example.teamplan.dto.TeamCreateRequest;
import org.example.teamplan.dto.TeamCreateResponse;
import org.example.teamplan.dto.TeamListResponse;
import org.example.teamplan.dto.TeamResponse;
import org.example.teamplan.dto.TeamSummaryResponse;
import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.Team;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

/** 팀 만들기와 조회 (api-spec A10~A12, A17). */
@Service
@RequiredArgsConstructor
public class TeamService {

    public static final int MAX_TEAMS_PER_USER = 10;   // policies 5장
    private static final int MAX_NAME_LENGTH = 30;     // P2
    private static final int TOKEN_BYTES = 32;         // P8
    private static final int CODE_LENGTH = 8;
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";   // I, O, 0, 1 제외

    private final TeamRepository teamRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final TeamAccessService teamAccessService;
    private final SecureRandom random = new SecureRandom();

    public TeamListResponse getMyTeams(Long userId) {
        List<TeamSummaryResponse> teams = new ArrayList<>();
        for (Membership membership : membershipRepository.findByUserIdOrderByJoinedAtDescIdDesc(userId)) {
            Team team = teamRepository.findById(membership.getTeamId()).orElse(null);
            if (team == null) {
                continue;
            }
            teams.add(new TeamSummaryResponse(team.getId(), team.getName(), roleOf(team, userId),
                    membershipRepository.countByTeamId(team.getId()), membership.getJoinedAt()));
        }
        return new TeamListResponse(teams);
    }

    @Transactional
    public TeamCreateResponse createTeam(Long userId, TeamCreateRequest request) {
        String name = request.getName();
        if (name.codePointCount(0, name.length()) > MAX_NAME_LENGTH) {
            List<FieldErrorResponse> fieldErrors = new ArrayList<>();
            fieldErrors.add(new FieldErrorResponse("name", "팀 이름은 1~30자로 입력해 주세요."));
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", fieldErrors, null);
        }
        userRepository.findForUpdateById(userId);
        if (membershipRepository.countByUserId(userId) >= MAX_TEAMS_PER_USER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "TEAM_LIMIT_REACHED");
        }

        Instant now = Instant.now();
        Team team = teamRepository.save(new Team(name, userId, newInviteToken(), newInviteCode(), now));
        membershipRepository.save(new Membership(null, team.getId(), userId, now));
        return new TeamCreateResponse(team.getId(), team.getName(), MemberRole.LEADER, 1,
                team.getInviteToken(), team.getInviteCode());
    }

    public TeamResponse getTeam(Long teamId, Long userId) {
        Team team = teamAccessService.requireMember(teamId, userId);
        return new TeamResponse(team.getId(), team.getName(), roleOf(team, userId), team.getLeaderUserId(),
                membershipRepository.countByTeamId(teamId));
    }

    public InviteResponse getInvite(Long teamId, Long userId) {
        Team team = teamAccessService.requireMember(teamId, userId);
        return new InviteResponse(team.getInviteToken(), team.getInviteCode());
    }

    /** 초대 재발급 (api-spec A18). 팀장만 할 수 있다. */
    @Transactional
    public InviteResponse reissueInvite(Long teamId, Long userId) {
        Team team = teamAccessService.requireLeaderForUpdate(teamId, userId);
        team.changeInvite(newInviteToken(), newInviteCode());
        return new InviteResponse(team.getInviteToken(), team.getInviteCode());
    }

    private MemberRole roleOf(Team team, Long userId) {
        if (team.getLeaderUserId().equals(userId)) {
            return MemberRole.LEADER;
        }
        return MemberRole.MEMBER;
    }

    private String newInviteToken() {
        String token;
        do {
            byte[] bytes = new byte[TOKEN_BYTES];
            random.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } while (teamRepository.existsByInviteToken(token));
        return token;
    }

    private String newInviteCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < CODE_LENGTH; i++) {
                builder.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            code = builder.toString();
        } while (teamRepository.existsByInviteCode(code));
        return code;
    }
}
