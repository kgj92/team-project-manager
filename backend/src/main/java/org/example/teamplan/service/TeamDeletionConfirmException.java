package org.example.teamplan.service;

import java.util.List;

import org.example.teamplan.dto.TeamToDeleteResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import lombok.Getter;

@Getter
public class TeamDeletionConfirmException extends ResponseStatusException {

    private final List<TeamToDeleteResponse> teamsToDelete;

    public TeamDeletionConfirmException(List<TeamToDeleteResponse> teamsToDelete) {
        super(HttpStatus.CONFLICT, "TEAM_DELETION_CONFIRM_REQUIRED");
        this.teamsToDelete = teamsToDelete;
    }
}
