package org.example.teamplan.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** 업무 담당자 (erd.md task_assignees). teamId는 업무가 속한 팀과 항상 같아야 한다. */
@Getter
@NoArgsConstructor
public class TaskAssignee {

    private Long taskId;
    private Long userId;
    private Long teamId;

    public TaskAssignee(Long taskId, Long userId, Long teamId) {
        this.taskId = taskId;
        this.userId = userId;
        this.teamId = teamId;
    }
}
