package org.example.teamplan.controller;

import org.example.teamplan.dto.MemberListResponse;
import org.example.teamplan.dto.LeaderChangeRequest;
import org.example.teamplan.dto.LeaveTeamResponse;
import org.example.teamplan.dto.TeamResponse;
import org.example.teamplan.service.MemberService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/api/teams/{teamId}/members")
    public ResponseEntity<MemberListResponse> getMemberList(@AuthenticationPrincipal Jwt jwt,
                                                            @PathVariable Long teamId) {
        return ResponseEntity.ok(memberService.getMemberList(teamId, userIdOf(jwt)));
    }

    @DeleteMapping("/api/teams/{teamId}/members/{targetUserId}")
    public ResponseEntity<Void> removeMember(@AuthenticationPrincipal Jwt jwt, @PathVariable Long teamId,
                                             @PathVariable Long targetUserId) {
        memberService.removeMember(teamId, userIdOf(jwt), targetUserId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/teams/{teamId}/leader")
    public ResponseEntity<TeamResponse> changeLeader(@AuthenticationPrincipal Jwt jwt, @PathVariable Long teamId,
                                                     @Valid @RequestBody LeaderChangeRequest request) {
        return ResponseEntity.ok(memberService.changeLeader(teamId, userIdOf(jwt), request));
    }

    @DeleteMapping("/api/teams/{teamId}/members/me")
    public ResponseEntity<LeaveTeamResponse> leaveTeam(@AuthenticationPrincipal Jwt jwt, @PathVariable Long teamId,
                                                       @RequestParam(defaultValue = "false") boolean confirmTeamDeletion) {
        return ResponseEntity.ok(memberService.leaveTeam(teamId, userIdOf(jwt), confirmTeamDeletion));
    }

    /** 검증을 통과한 토큰의 sub가 회원 ID다. */
    private Long userIdOf(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
