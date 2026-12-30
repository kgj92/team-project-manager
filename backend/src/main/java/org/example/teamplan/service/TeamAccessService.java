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
}
