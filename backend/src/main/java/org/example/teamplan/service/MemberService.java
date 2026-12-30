package org.example.teamplan.service;

import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.dto.MemberListResponse;
import org.example.teamplan.dto.MemberResponse;
import org.example.teamplan.dto.MemberRole;
import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.Team;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;

    /** 팀원 목록 (api-spec A19). 참여 시각 빠른 순, 같으면 소속 id 순. */
    public MemberListResponse getMemberList(Long teamId, Long userId) {
        Team team = teamRepository.findById(teamId).orElse(null);
        if (team == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }
        if (membershipRepository.findByTeamIdAndUserId(teamId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
        }

        List<Membership> memberships = membershipRepository.findByTeamId(teamId);
        memberships.sort((a, b) -> {
            int compared = a.getJoinedAt().compareTo(b.getJoinedAt());
            if (compared != 0) {
                return compared;
            }
            return a.getId().compareTo(b.getId());
        });

        List<MemberResponse> members = new ArrayList<>();
        for (Membership membership : memberships) {
            User user = userRepository.findById(membership.getUserId()).orElse(null);
            if (user == null) {
                continue;
            }
            MemberRole role = MemberRole.MEMBER;
            if (user.getId().equals(team.getLeaderUserId())) {
                role = MemberRole.LEADER;
            }
            members.add(new MemberResponse(user.getId(), user.getName(), role, membership.getJoinedAt()));
        }
        return new MemberListResponse(members);
    }
}
