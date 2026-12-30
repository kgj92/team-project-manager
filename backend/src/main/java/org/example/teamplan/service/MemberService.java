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

import org.example.teamplan.dto.LeaderChangeRequest;
import org.example.teamplan.dto.LeaveTeamResponse;
import org.example.teamplan.dto.TeamResponse;
import org.example.teamplan.dto.TeamToDeleteResponse;

import jakarta.transaction.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final TeamAccessService teamAccessService;
    private final TeamService teamService;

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

    /** 팀원 내보내기 (api-spec A20). 담당자 행은 DB가 함께 지운다. */
    @Transactional
    public void removeMember(Long teamId, Long userId, Long targetUserId) {
        Team team = teamAccessService.requireLeaderForUpdate(teamId, userId);
        Membership target = membershipRepository.findByTeamIdAndUserId(teamId, targetUserId);
        if (target == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND");
        }
        if (team.getLeaderUserId().equals(targetUserId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LEADER_CANNOT_BE_REMOVED");
        }
        membershipRepository.delete(target);
    }

    /** 팀장 위임 (api-spec A21). */
    @Transactional
    public TeamResponse changeLeader(Long teamId, Long userId, LeaderChangeRequest request) {
        Team team = teamAccessService.requireLeaderForUpdate(teamId, userId);
        if (userId.equals(request.getUserId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "INVALID_LEADER_TARGET");
        }
        if (membershipRepository.findByTeamIdAndUserId(teamId, request.getUserId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND");
        }
        team.changeLeader(request.getUserId());
        return teamService.getTeam(teamId, userId);
    }

    /**
     * 팀 탈퇴 (api-spec A22, policies 4.1·4.2). 팀장이 나가면 가장 먼저 참여한 팀원에게 넘긴다.
     * 마지막 한 명이면 확인을 받은 뒤 팀과 업무를 삭제한다.
     */
    @Transactional
    public LeaveTeamResponse leaveTeam(Long teamId, Long userId, boolean confirmTeamDeletion) {
        Team team = teamAccessService.requireMemberForUpdate(teamId, userId);
        Membership mine = null;
        Membership successor = null;
        for (Membership membership : membershipRepository.findForUpdateByTeamIdOrderByJoinedAtAscIdAsc(teamId)) {
            if (membership.getUserId().equals(userId)) {
                mine = membership;
            } else if (successor == null) {
                successor = membership;
            }
        }
        if (successor == null) {
            if (!confirmTeamDeletion) {
                List<TeamToDeleteResponse> teamsToDelete = new ArrayList<>();
                teamsToDelete.add(new TeamToDeleteResponse(team.getId(), team.getName()));
                throw new TeamDeletionConfirmException(teamsToDelete);
            }
            teamRepository.delete(team);   // 소속, 업무, 담당자는 DB가 함께 지운다
            return new LeaveTeamResponse(true, null);
        }
        Long newLeaderUserId = null;
        if (team.getLeaderUserId().equals(userId)) {
            newLeaderUserId = successor.getUserId();
            team.changeLeader(newLeaderUserId);
        }
        membershipRepository.delete(mine);
        return new LeaveTeamResponse(false, newLeaderUserId);
    }
}
