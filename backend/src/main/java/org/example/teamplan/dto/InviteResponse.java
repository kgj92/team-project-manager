package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 초대 링크·코드 (api-spec A17) */
@Getter
@AllArgsConstructor
public class InviteResponse {

    private String inviteToken;
    private String inviteCode;
}
