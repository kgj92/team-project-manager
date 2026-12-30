package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TeamToDeleteResponse {

    private Long teamId;
    private String name;
}
