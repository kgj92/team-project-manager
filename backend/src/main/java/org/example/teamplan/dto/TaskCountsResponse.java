package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 업무 요약 숫자 (api-spec A23 summary). */
@Getter
@AllArgsConstructor
public class TaskCountsResponse {

    private int total;
    private int todo;
    private int inProgress;
    private int done;
    private int late;
    private int soon;
    private int unassigned;
}
