package org.example.teamplan.service;

import org.example.teamplan.entity.Team;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.TeamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

/** 팀 접근 확인 (architecture 5.3). 없는 팀은 404, 멤버가 아니면 403이다. */
@Service
@RequiredArgsConstructor
public class TeamAccessService {

    private final TeamRepository teamRepository;
    private final MembershipRepository membershipRepository;

    public Team requireMember(Long teamId, Long userId) {
        Team team = teamRepository.findById(teamId).orElse(null);
        if (team == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }
        if (membershipRepository.findByTeamIdAndUserId(teamId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
        }
        return team;
    }

    /**
     * 팀장 전용 동작. 팀 행을 잠근 채 돌려주므로 트랜잭션 안에서 가장 먼저 호출한다.
     * 잠금을 먼저 잡아야 그 뒤의 조회가 앞선 변경의 결과를 본다.
     */
    public Team requireLeaderForUpdate(Long teamId, Long userId) {
        Team team = requireMemberForUpdate(teamId, userId);
        if (!team.getLeaderUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "LEADER_ONLY");
        }
        return team;
    }

    public Team requireMemberForUpdate(Long teamId, Long userId) {
        Team team = teamRepository.findForUpdateById(teamId);
        if (team == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }
        if (membershipRepository.findByTeamIdAndUserId(teamId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
        }
        return team;
    }
}
