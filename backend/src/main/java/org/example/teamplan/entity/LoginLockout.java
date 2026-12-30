package org.example.teamplan.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 이메일별 로그인 실패 횟수와 잠금 시각 (erd.md login_lockouts). */
@Entity
@Table(name = "login_lockouts")
@Getter
@NoArgsConstructor
public class LoginLockout {

    @Id
    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "fail_count", nullable = false)
    private int failCount;

    @Column(name = "last_failed_at", nullable = false)
    private Instant lastFailedAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    public void reset() {
        this.failCount = 0;
        this.lockedUntil = null;
    }

    public void recordFailure(Instant now) {
        this.failCount = this.failCount + 1;
        this.lastFailedAt = now;
    }

    public void lockUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
    }
}
