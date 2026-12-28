package org.example.teamplan.entity;

import java.time.Instant;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 업무 (erd.md tasks). 새 업무는 id를 null로 만들고 Repository가 저장할 때 id를 붙인다. */
@Getter
@NoArgsConstructor
public class Task {

    private Long id;
    private Long teamId;
    private String title;
    private String description;
    private LocalDate dueDate;
    private TaskStatus status;
    private Long createdByUserId;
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

    /** 임시 저장소가 자동 증가 id를 붙일 때 사용한다. JPA 연동 단계에서는 DB가 id를 만든다. */
    public void assignId(Long id) {
        this.id = id;
    }
}
