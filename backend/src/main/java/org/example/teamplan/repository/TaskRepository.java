package org.example.teamplan.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.entity.Task;
import org.example.teamplan.entity.TaskStatus;
import org.springframework.stereotype.Repository;

/**
 * 임시 저장소: 서버 메모리의 ArrayList에 가상 업무를 둔다.
 * 등록과 목록 조회가 같은 인스턴스를 쓰므로 등록한 업무가 바로 목록에 나온다. 서버를 다시 켜면 처음 상태로 돌아간다.
 */
@Repository
public class TaskRepository {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final List<Task> tasks = new ArrayList<>();

    // 가상 데이터의 최대 id는 12다. 새 업무는 100부터 번호를 받는다.
    private Long nextId = 100L;

    public TaskRepository() {
        LocalDate today = LocalDate.now(KST);

        // 팀 1 (프로토타입 예시 데이터와 같은 구성)
        addSample(1L, 1L, "사용자 인터뷰 질문지 작성", "팀원 각자 3개씩 질문을 가져오기.", today.minusDays(2), TaskStatus.IN_PROGRESS, 1L, today.minusDays(12));
        addSample(2L, 1L, "경쟁 서비스 3곳 조사", "", today.plusDays(1), TaskStatus.IN_PROGRESS, 2L, today.minusDays(10));
        addSample(3L, 1L, "발표 자료 초안", "10장 이내. 문제 정의와 해결 방안 중심.", today.plusDays(3), TaskStatus.TODO, 1L, today.minusDays(6));
        addSample(4L, 1L, "로고 시안 2종", "", today.plusDays(9), TaskStatus.TODO, 4L, today.minusDays(5));
        addSample(5L, 1L, "회의록 정리", "지난 주 회의 내용 공유 폴더에 올리기.", null, TaskStatus.TODO, 3L, today.minusDays(4));
        addSample(6L, 1L, "팀 주제 확정", "", today.minusDays(8), TaskStatus.DONE, 1L, today.minusDays(25));
        addSample(7L, 1L, "역할 분담표 작성", "", today.minusDays(5), TaskStatus.DONE, 1L, today.minusDays(20));
        addSample(8L, 1L, "화면 흐름도 그리기", "", today.plusDays(6), TaskStatus.IN_PROGRESS, 2L, today.minusDays(3));
        addSample(9L, 1L, "참고 자료 링크 모으기", "", null, TaskStatus.TODO, 1L, today.minusDays(2));

        // 팀 2 (개발용 사용자는 이 팀의 멤버가 아니다)
        addSample(10L, 2L, "백준 문제 5개 풀기", "", today.plusDays(2), TaskStatus.TODO, 5L, today.minusDays(3));
        addSample(11L, 2L, "스터디 일정 정하기", "", null, TaskStatus.TODO, 6L, today.minusDays(2));
        addSample(12L, 2L, "정리 노트 작성", "", today.minusDays(1), TaskStatus.IN_PROGRESS, 5L, today.minusDays(4));
    }

    private void addSample(Long id, Long teamId, String title, String description, LocalDate dueDate,
                           TaskStatus status, Long createdByUserId, LocalDate createdDate) {
        Instant createdAt = createdDate.atStartOfDay(KST).toInstant();
        tasks.add(new Task(id, teamId, title, description, dueDate, status, createdByUserId, createdAt));
    }

    /** 업무를 저장하고 저장된 객체를 반환한다. id가 없으면 nextId로 새 id를 붙인다. */
    public Task save(Task task) {
        if (task.getId() == null) {
            task.assignId(nextId);
            nextId = nextId + 1;
        }
        tasks.add(task);
        return task;
    }

    public void delete(Task task) {
        tasks.remove(task);
    }

    /** 그 팀의 업무가 아니거나 없으면 null을 반환한다. */
    public Task findByIdAndTeamId(Long id, Long teamId) {
        for (Task task : tasks) {
            if (task.getId().equals(id) && task.getTeamId().equals(teamId)) {
                return task;
            }
        }
        return null;
    }

    /** 팀의 업무 전체. 마감일이 빠른 순, 마감일이 없는 업무는 아래, 같으면 id 순. 없으면 빈 목록을 반환한다. */
    public List<Task> findByTeamIdOrdered(Long teamId) {
        List<Task> result = new ArrayList<>();
        for (Task task : tasks) {
            if (task.getTeamId().equals(teamId)) {
                result.add(task);
            }
        }
        result.sort((a, b) -> {
            if (a.getDueDate() == null && b.getDueDate() == null) {
                return a.getId().compareTo(b.getId());
            }
            if (a.getDueDate() == null) {
                return 1;
            }
            if (b.getDueDate() == null) {
                return -1;
            }
            int compared = a.getDueDate().compareTo(b.getDueDate());
            if (compared != 0) {
                return compared;
            }
            return a.getId().compareTo(b.getId());
        });
        return result;
    }
}
