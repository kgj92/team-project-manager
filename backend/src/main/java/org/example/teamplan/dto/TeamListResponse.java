package org.example.teamplan.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 내 팀 목록 (api-spec A10) */
@Getter
@AllArgsConstructor
public class TeamListResponse {

    private List<TeamSummaryResponse> teams;
}
