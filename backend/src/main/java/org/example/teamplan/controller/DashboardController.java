package org.example.teamplan.controller;

import org.example.teamplan.dto.DashboardResponse;
import org.example.teamplan.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/api/teams/{teamId}/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(@AuthenticationPrincipal Jwt jwt,
                                                          @PathVariable Long teamId) {
        return ResponseEntity.ok(dashboardService.getDashboard(teamId, userIdOf(jwt)));
    }

    /** 검증을 통과한 토큰의 sub가 회원 ID다. */
    private Long userIdOf(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
