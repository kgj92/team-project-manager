package org.example.teamplan.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.example.teamplan.entity.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 업무 상세 (api-spec A24, A25 응답). TaskSummaryResponse에 description이 더해진다. */
@Getter
@AllArgsConstructor
public class TaskDetailResponse {

    private Long taskId;
    private String title;
    private String description;
    private LocalDate dueDate;
    private TaskStatus status;
    private DeadlineState deadlineState;
    private List<AssigneeResponse> assignees;
    private CreatedByResponse createdBy;
    private Instant createdAt;
}
