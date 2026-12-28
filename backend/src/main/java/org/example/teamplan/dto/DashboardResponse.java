package org.example.teamplan.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DashboardResponse {

    private TaskCountsResponse summary;
    private List<WorkloadResponse> workloads;
    private List<TaskSummaryResponse> attentionTasks;
}
