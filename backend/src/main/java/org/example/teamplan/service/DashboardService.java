package org.example.teamplan.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.example.teamplan.dto.AssigneeResponse;
import org.example.teamplan.dto.DashboardResponse;
import org.example.teamplan.dto.DeadlineState;
import org.example.teamplan.dto.MemberResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.dto.TaskSummaryResponse;
import org.example.teamplan.dto.WorkloadResponse;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TaskService taskService;
    private final MemberService memberService;

    /** 대시보드 (api-spec A29). 요약과 지연·임박 판정은 보드 목록(A23)과 같은 결과를 쓴다. */
    public DashboardResponse getDashboard(Long teamId, Long userId) {
        // 팀 존재와 소속은 getTaskList에서 확인한다
        TaskListResponse taskList = taskService.getTaskList(teamId, userId);
        List<MemberResponse> members = memberService.getMemberList(teamId, userId).getMembers();

        Map<Long, Double> loads = new HashMap<>();
        List<TaskSummaryResponse> attentionTasks = new ArrayList<>();
        for (TaskSummaryResponse task : taskList.getTasks()) {
            for (AssigneeResponse assignee : task.getAssignees()) {
                double share = 1.0 / task.getAssignees().size();
                loads.put(assignee.getUserId(), loads.getOrDefault(assignee.getUserId(), 0.0) + share);
            }
            if (task.getDeadlineState() != DeadlineState.NONE) {
                attentionTasks.add(task);   // 목록이 이미 마감일 빠른 순이다
            }
        }

        List<WorkloadResponse> workloads = new ArrayList<>();
        for (MemberResponse member : members) {
            double load = loads.getOrDefault(member.getUserId(), 0.0);
            workloads.add(new WorkloadResponse(member.getUserId(), member.getName(), roundToTenth(load)));
        }
        return new DashboardResponse(taskList.getSummary(), workloads, attentionTasks);
    }

    /** 합산한 뒤 한 번만 소수 첫째 자리로 반올림한다. 1e-9는 실수 합산 오차를 보정한다. */
    private double roundToTenth(double value) {
        return Math.round(value * 10 + 1e-9) / 10.0;
    }
}
