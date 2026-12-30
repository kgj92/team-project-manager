package org.example.teamplan.controller;

import org.example.teamplan.dto.InviteCheckResponse;
import org.example.teamplan.dto.JoinResponse;
import org.example.teamplan.service.InviteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class InviteController {

    private final InviteService inviteService;

    /** 로그인하지 않아도 열 수 있다. */
    @GetMapping("/api/invites/{token}")
    public ResponseEntity<InviteCheckResponse> check(@PathVariable String token) {
        return ResponseEntity.ok(inviteService.check(token));
    }

    @PostMapping("/api/invites/{token}/join")
    public ResponseEntity<JoinResponse> join(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
        return ResponseEntity.ok(inviteService.joinByToken(Long.valueOf(jwt.getSubject()), token));
    }
}
