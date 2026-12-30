package org.example.teamplan.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 409 TEAM_DELETION_CONFIRM_REQUIRED (api-spec A9). 내가 속한 팀이므로 이름을 담는다. */
@Getter
@AllArgsConstructor
public class TeamDeletionErrorResponse {

    private String code;
    private String message;
    private List<TeamToDeleteResponse> teamsToDelete;
}
