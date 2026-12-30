package org.example.teamplan.entity;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 팀 (erd.md teams). 초대 토큰·코드의 값은 초대 기능 단계에서 만든다. */
@Entity
@Table(name = "teams")
@Getter
@NoArgsConstructor
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 30)
    private String name;

    @Column(name = "leader_user_id", nullable = false)
    private Long leaderUserId;

    @Column(name = "invite_token", nullable = false, unique = true, length = 64)
    private String inviteToken;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "invite_code", nullable = false, unique = true, length = 8)
    private String inviteCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** 새 팀. 만든 사람이 팀장이다. */
    /** 재발급. 링크와 코드를 함께 바꿔 이전 값을 바로 무효로 만든다. */
    public void changeInvite(String inviteToken, String inviteCode) {
        this.inviteToken = inviteToken;
        this.inviteCode = inviteCode;
    }

    public void changeLeader(Long leaderUserId) {
        this.leaderUserId = leaderUserId;
    }

    public Team(String name, Long leaderUserId, String inviteToken, String inviteCode, Instant createdAt) {
        this.name = name;
        this.leaderUserId = leaderUserId;
        this.inviteToken = inviteToken;
        this.inviteCode = inviteCode;
        this.createdAt = createdAt;
    }

    public Team(Long id, String name, Long leaderUserId, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.leaderUserId = leaderUserId;
        this.createdAt = createdAt;
    }
}
