package org.example.teamplan.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.example.teamplan.entity.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 업무 목록의 항목 (api-spec A23 tasks[]). 설명은 담지 않는다. */
@Getter
@AllArgsConstructor
public class TaskSummaryResponse {

    private Long taskId;
    private String title;
    private LocalDate dueDate;
    private TaskStatus status;
    private DeadlineState deadlineState;
    private List<AssigneeResponse> assignees;
    private CreatedByResponse createdBy;
    private Instant createdAt;
}
