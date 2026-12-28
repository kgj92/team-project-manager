package org.example.teamplan.entity;

import java.io.Serializable;
import java.util.Objects;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/** task_assignees의 복합 기본키 (task_id, user_id). */
@NoArgsConstructor
@AllArgsConstructor
public class TaskAssigneeId implements Serializable {

    private Long taskId;
    private Long userId;

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TaskAssigneeId)) {
            return false;
        }
        TaskAssigneeId id = (TaskAssigneeId) other;
        return Objects.equals(taskId, id.taskId) && Objects.equals(userId, id.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(taskId, userId);
    }
}
