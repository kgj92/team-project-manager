package org.example.teamplan.controller;

import org.example.teamplan.dto.InviteResponse;
import org.example.teamplan.dto.JoinByCodeRequest;
import org.example.teamplan.dto.JoinResponse;
import org.example.teamplan.dto.TeamCreateRequest;
import org.example.teamplan.dto.TeamCreateResponse;
import org.example.teamplan.dto.TeamListResponse;
import org.example.teamplan.dto.TeamResponse;
import org.example.teamplan.service.InviteService;
import org.example.teamplan.service.TeamService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final InviteService inviteService;

    @GetMapping("/api/teams")
    public ResponseEntity<TeamListResponse> getMyTeams(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(teamService.getMyTeams(userIdOf(jwt)));
    }

    @PostMapping("/api/teams")
    public ResponseEntity<TeamCreateResponse> createTeam(@AuthenticationPrincipal Jwt jwt,
                                                         @Valid @RequestBody TeamCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.createTeam(userIdOf(jwt), request));
    }

    @PostMapping("/api/teams/join-by-code")
    public ResponseEntity<JoinResponse> joinByCode(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody JoinByCodeRequest request) {
        return ResponseEntity.ok(inviteService.joinByCode(userIdOf(jwt), request));
    }

    @GetMapping("/api/teams/{teamId}")
    public ResponseEntity<TeamResponse> getTeam(@AuthenticationPrincipal Jwt jwt, @PathVariable Long teamId) {
        return ResponseEntity.ok(teamService.getTeam(teamId, userIdOf(jwt)));
    }

    @PostMapping("/api/teams/{teamId}/invite/reissue")
    public ResponseEntity<InviteResponse> reissueInvite(@AuthenticationPrincipal Jwt jwt, @PathVariable Long teamId) {
        return ResponseEntity.ok(teamService.reissueInvite(teamId, userIdOf(jwt)));
    }

    @GetMapping("/api/teams/{teamId}/invite")
    public ResponseEntity<InviteResponse> getInvite(@AuthenticationPrincipal Jwt jwt, @PathVariable Long teamId) {
        return ResponseEntity.ok(teamService.getInvite(teamId, userIdOf(jwt)));
    }

    private Long userIdOf(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
