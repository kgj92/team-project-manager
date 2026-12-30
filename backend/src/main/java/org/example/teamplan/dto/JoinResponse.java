package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 참여 결과 (api-spec A14, A16) */
@Getter
@AllArgsConstructor
public class JoinResponse {

    private Long teamId;
    private boolean alreadyMember;
}
