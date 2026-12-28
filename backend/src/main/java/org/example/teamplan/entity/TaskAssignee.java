package org.example.teamplan.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 업무 담당자 (erd.md task_assignees). teamId는 업무가 속한 팀과 항상 같아야 한다. */
@Entity
@Table(name = "task_assignees")
@IdClass(TaskAssigneeId.class)
@Getter
@NoArgsConstructor
public class TaskAssignee {

    @Id
    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    public TaskAssignee(Long taskId, Long userId, Long teamId) {
        this.taskId = taskId;
        this.userId = userId;
        this.teamId = teamId;
    }
}
