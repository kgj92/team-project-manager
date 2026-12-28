package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 만든 사람. 계정을 삭제했거나 지금 팀 멤버가 아니면 userId와 name이 모두 null이다. */
@Getter
@AllArgsConstructor
public class CreatedByResponse {

    private Long userId;
    private String name;
}
