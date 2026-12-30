package org.example.teamplan.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.example.teamplan.dto.FieldErrorResponse;
import org.example.teamplan.dto.NameChangeRequest;
import org.example.teamplan.dto.TeamToDeleteResponse;
import org.example.teamplan.dto.UserResponse;
import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.Team;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.AttemptLogRepository;
import org.example.teamplan.repository.LoginLockoutRepository;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.TaskAssigneeRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

/** 내 계정 (api-spec A6, A7, A9). */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MAX_NAME_LENGTH = 20;   // P2

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final MembershipRepository membershipRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final LoginLockoutRepository loginLockoutRepository;
    private final AttemptLogRepository attemptLogRepository;

    /** 내 정보. 토큰 검증 뒤에 회원이 사라진 경우는 로그인하지 않은 것으로 본다. */
    public UserResponse getMe(Long userId) {
        return toResponse(findMe(userRepository.findById(userId).orElse(null)));
    }

    @Transactional
    public UserResponse changeName(Long userId, NameChangeRequest request) {
        String name = request.getName();
        if (name.codePointCount(0, name.length()) > MAX_NAME_LENGTH) {
            List<FieldErrorResponse> fieldErrors = new ArrayList<>();
            fieldErrors.add(new FieldErrorResponse("name", "이름은 1~20자로 입력해 주세요."));
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", fieldErrors, null);
        }
        User user = findMe(userRepository.findById(userId).orElse(null));
        user.changeName(name);
        return toResponse(user);
    }

    /**
     * 계정 삭제. 모든 팀에 탈퇴 규칙(policies 4.1, 4.2)을 적용한다. 잠금 순서는 회원 → 팀 id 오름차순이다.
     * 혼자 남은 팀이 있는데 확인이 없으면 아무것도 바꾸지 않는다.
     */
    @Transactional
    public void deleteAccount(Long userId, boolean confirmTeamDeletion) {
        User user = findMe(userRepository.findForUpdateById(userId));

        List<Membership> mine = membershipRepository.findByUserIdOrderByJoinedAtDescIdDesc(userId);
        mine.sort(Comparator.comparing(Membership::getTeamId));

        List<Team> teams = new ArrayList<>();
        List<Membership> successors = new ArrayList<>();   // 팀마다 남은 사람 중 가장 먼저 참여한 사람, 없으면 null
        List<TeamToDeleteResponse> teamsToDelete = new ArrayList<>();
        for (Membership membership : mine) {
            Team team = teamRepository.findForUpdateById(membership.getTeamId());
            Membership successor = null;
            for (Membership other : membershipRepository.findForUpdateByTeamIdOrderByJoinedAtAscIdAsc(team.getId())) {
                if (!other.getUserId().equals(userId)) {
                    successor = other;
                    break;
                }
            }
            teams.add(team);
            successors.add(successor);
            if (successor == null) {
                teamsToDelete.add(new TeamToDeleteResponse(team.getId(), team.getName()));
            }
        }
        if (!teamsToDelete.isEmpty() && !confirmTeamDeletion) {
            throw new TeamDeletionConfirmException(teamsToDelete);
        }

        for (int i = 0; i < mine.size(); i++) {
            Team team = teams.get(i);
            if (successors.get(i) == null) {
                teamRepository.delete(team);   // 소속과 DB의 업무는 DB가 함께 지운다
            } else {
                if (team.getLeaderUserId().equals(userId)) {
                    team.changeLeader(successors.get(i).getUserId());
                }
                membershipRepository.delete(mine.get(i));
            }
        }

        loginLockoutRepository.findById(user.getEmail()).ifPresent(loginLockoutRepository::delete);
        attemptLogRepository.deleteByAttemptKey(user.getEmail());
        attemptLogRepository.deleteByAttemptKey(String.valueOf(userId));
        userRepository.delete(user);
        userRepository.flush();
        // 업무 담당자는 아직 메모리에 있어 DB가 지워 주지 않는다. DB 처리가 모두 끝난 뒤에 지운다.
        taskAssigneeRepository.deleteByUserId(userId);
    }

    private User findMe(User user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED");
        }
        return user;
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
