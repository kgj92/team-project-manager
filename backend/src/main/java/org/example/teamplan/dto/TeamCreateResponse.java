package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 팀 생성 결과 (api-spec A11) */
@Getter
@AllArgsConstructor
public class TeamCreateResponse {

    private Long teamId;
    private String name;
    private MemberRole myRole;
    private long memberCount;
    private String inviteToken;
    private String inviteCode;
}
