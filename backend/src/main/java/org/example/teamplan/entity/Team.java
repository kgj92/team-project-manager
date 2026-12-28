package org.example.teamplan.entity;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 팀 (erd.md teams). 초대 토큰·코드는 초대 기능 단계에서 추가한다. */
@Getter
@NoArgsConstructor
public class Team {

    private Long id;
    private String name;
    private Long leaderUserId;
    private Instant createdAt;

    public Team(Long id, String name, Long leaderUserId, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.leaderUserId = leaderUserId;
        this.createdAt = createdAt;
    }
}
