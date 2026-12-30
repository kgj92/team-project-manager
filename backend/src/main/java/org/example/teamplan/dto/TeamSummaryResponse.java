package org.example.teamplan.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 내 팀 목록의 한 팀 */
@Getter
@AllArgsConstructor
public class TeamSummaryResponse {

    private Long teamId;
    private String name;
    private MemberRole myRole;
    private long memberCount;
    private Instant joinedAt;
}
