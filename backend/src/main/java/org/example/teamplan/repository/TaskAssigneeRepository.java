package org.example.teamplan.repository;

import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.entity.TaskAssignee;
import org.springframework.stereotype.Repository;

/** 임시 저장소: 서버 메모리의 ArrayList에 가상 담당자 연결을 둔다. 담당자가 없는 업무는 행이 없다(미배정). */
@Repository
public class TaskAssigneeRepository {

    private final List<TaskAssignee> taskAssignees = new ArrayList<>();

    public TaskAssigneeRepository() {
        // 팀 1
        addSample(1L, 1L, 2L);
        addSample(2L, 1L, 1L);
        addSample(2L, 1L, 3L);
        addSample(3L, 1L, 3L);
        addSample(3L, 1L, 4L);
        addSample(3L, 1L, 1L);
        addSample(4L, 1L, 4L);
        // 5번 업무는 미배정
        addSample(6L, 1L, 1L);
        addSample(6L, 1L, 2L);
        addSample(6L, 1L, 3L);
        addSample(6L, 1L, 4L);
        addSample(7L, 1L, 1L);
        addSample(8L, 1L, 2L);
        // 9번 업무는 미배정

        // 팀 2
        addSample(10L, 2L, 5L);
        addSample(10L, 2L, 6L);
        // 11번 업무는 미배정
        addSample(12L, 2L, 5L);
    }

    private void addSample(Long taskId, Long teamId, Long userId) {
        taskAssignees.add(new TaskAssignee(taskId, userId, teamId));
    }

    /** 담당자 연결을 저장하고 저장된 객체를 반환한다. teamId는 업무의 teamId와 같아야 한다. */
    public TaskAssignee save(TaskAssignee taskAssignee) {
        taskAssignees.add(taskAssignee);
        return taskAssignee;
    }

    public void deleteByTaskId(Long taskId) {
        for (int i = taskAssignees.size() - 1; i >= 0; i--) {
            if (taskAssignees.get(i).getTaskId().equals(taskId)) {
                taskAssignees.remove(i);
            }
        }
    }

    /** 계정을 삭제한 사람을 모든 담당자에서 뺀다. */
    public void deleteByUserId(Long userId) {
        for (int i = taskAssignees.size() - 1; i >= 0; i--) {
            if (taskAssignees.get(i).getUserId().equals(userId)) {
                taskAssignees.remove(i);
            }
        }
    }

    /** 팀의 모든 업무의 담당자 연결. 없으면 빈 목록을 반환한다. */
    public List<TaskAssignee> findByTeamId(Long teamId) {
        List<TaskAssignee> result = new ArrayList<>();
        for (TaskAssignee taskAssignee : taskAssignees) {
            if (taskAssignee.getTeamId().equals(teamId)) {
                result.add(taskAssignee);
            }
        }
        return result;
    }
}
