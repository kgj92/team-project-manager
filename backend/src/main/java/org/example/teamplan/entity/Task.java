package org.example.teamplan.entity;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 업무 (erd.md tasks). 새 업무는 id를 null로 만들고 Repository가 저장할 때 id를 붙인다. */
@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false, updatable = false)
    private Long teamId;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private TaskStatus status;

    @Column(name = "created_by", updatable = false)
    private Long createdByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Task(Long id, Long teamId, String title, String description, LocalDate dueDate,
                TaskStatus status, Long createdByUserId, Instant createdAt) {
        this.id = id;
        this.teamId = teamId;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.status = status;
        this.createdByUserId = createdByUserId;
        this.createdAt = createdAt;
    }

    /** 수정 화면에서 바꾸는 항목만 바꾼다. 팀, 만든 사람, 만든 시각, 상태는 그대로다. */
    public void update(String title, String description, LocalDate dueDate) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
    }

    public void changeStatus(TaskStatus status) {
        this.status = status;
    }

    /** 임시 저장소가 자동 증가 id를 붙일 때 사용한다. JPA 연동 단계에서는 DB가 id를 만든다. */
    public void assignId(Long id) {
        this.id = id;
    }
}
