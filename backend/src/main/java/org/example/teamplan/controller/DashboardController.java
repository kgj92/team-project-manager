package org.example.teamplan.controller;

import org.example.teamplan.dto.DashboardResponse;
import org.example.teamplan.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    // TODO: 로그인(세션) 구현 단계에서 로그인한 사용자로 바꾼다. TaskController의 개발용 사용자와 같다.
    private static final Long DEV_USER_ID = 1L;

    private final DashboardService dashboardService;

    @GetMapping("/api/teams/{teamId}/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(@PathVariable Long teamId) {
        return ResponseEntity.ok(dashboardService.getDashboard(teamId, DEV_USER_ID));
    }
}
