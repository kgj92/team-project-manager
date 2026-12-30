package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 팀 정보 (api-spec A12) */
@Getter
@AllArgsConstructor
public class TeamResponse {

    private Long teamId;
    private String name;
    private MemberRole myRole;
    private Long leaderUserId;
    private long memberCount;
}
