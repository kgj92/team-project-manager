package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 팀원 한 명의 업무량 (api-spec A29 workloads[]). */
@Getter
@AllArgsConstructor
public class WorkloadResponse {

    private Long userId;
    private String name;
    private double load;
}
