package org.example.teamplan.entity;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 팀 소속 (erd.md memberships). 팀장 여부는 Team.leaderUserId로 판단한다. */
@Getter
@NoArgsConstructor
public class Membership {

    private Long id;
    private Long teamId;
    private Long userId;
    private Instant joinedAt;

    public Membership(Long id, Long teamId, Long userId, Instant joinedAt) {
        this.id = id;
        this.teamId = teamId;
        this.userId = userId;
        this.joinedAt = joinedAt;
    }
}
