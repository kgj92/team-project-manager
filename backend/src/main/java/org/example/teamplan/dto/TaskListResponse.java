package org.example.teamplan.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskListResponse {

    private List<TaskSummaryResponse> tasks;
    private TaskCountsResponse summary;
}
