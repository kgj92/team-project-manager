package org.example.teamplan.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 시도 제한 기록 (erd.md attempt_logs). */
@Entity
@Table(name = "attempt_logs")
@Getter
@NoArgsConstructor
public class AttemptLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "attempt_type", nullable = false, length = 30)
    private String attemptType;

    @Column(name = "attempt_key", nullable = false, length = 255)
    private String attemptKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public AttemptLog(String attemptType, String attemptKey, Instant createdAt) {
        this.attemptType = attemptType;
        this.attemptKey = attemptKey;
        this.createdAt = createdAt;
    }
}
