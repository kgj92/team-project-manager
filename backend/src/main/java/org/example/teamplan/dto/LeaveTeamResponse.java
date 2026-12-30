package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 팀 탈퇴 결과 (api-spec A22). */
@Getter
@AllArgsConstructor
public class LeaveTeamResponse {

    private boolean teamDeleted;
    private Long newLeaderUserId;
}
