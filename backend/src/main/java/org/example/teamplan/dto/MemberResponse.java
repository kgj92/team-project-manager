package org.example.teamplan.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 팀원 (api-spec A19). 이메일은 담지 않는다. */
@Getter
@AllArgsConstructor
public class MemberResponse {

    private Long userId;
    private String name;
    private MemberRole role;
    private Instant joinedAt;
}
