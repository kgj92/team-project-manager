package org.example.teamplan.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.example.teamplan.dto.AssigneeResponse;
import org.example.teamplan.dto.CreatedByResponse;
import org.example.teamplan.dto.DeadlineState;
import org.example.teamplan.dto.TaskCountsResponse;
import org.example.teamplan.dto.TaskCreateRequest;
import org.example.teamplan.dto.TaskDetailResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.dto.TaskStatusRequest;
import org.example.teamplan.dto.TaskSummaryResponse;
import org.example.teamplan.dto.TaskUpdateRequest;
import org.example.teamplan.entity.Membership;
import org.example.teamplan.entity.Task;
import org.example.teamplan.entity.TaskAssignee;
import org.example.teamplan.entity.TaskStatus;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.MembershipRepository;
import org.example.teamplan.repository.TaskAssigneeRepository;
import org.example.teamplan.repository.TaskRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int SOON_DAYS = 3;   // 마감 3일 이내는 임박 (policies 4.5, 고정값)
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;
    private static final int MAX_ASSIGNEES = 30;
    private static final LocalDate MIN_DUE_DATE = LocalDate.of(2000, 1, 1);
    private static final LocalDate MAX_DUE_DATE = LocalDate.of(2099, 12, 31);

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final TaskRepository taskRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;

    // ------------------------------------------------------------------
    // 업무 목록 조회 (api-spec A23)
    // ------------------------------------------------------------------

    public TaskListResponse getTaskList(Long teamId, Long userId) {
        // 1. 팀 존재 확인: 없으면 404
        if (!teamRepository.existsById(teamId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }
        // 2. 팀 소속 확인: 멤버가 아니면 403
        if (membershipRepository.findByTeamIdAndUserId(teamId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
        }

        // 3. 조회
        List<Task> tasks = taskRepository.findByTeamIdOrdered(teamId);
        Map<Long, String> memberNames = findMemberNames(teamId);
        Map<Long, List<Long>> assigneeIdsByTask = findAssigneeIdsByTask(teamId);

        // 4. 응답 DTO로 변환
        List<TaskSummaryResponse> items = new ArrayList<>();
        for (Task task : tasks) {
            List<Long> assigneeIds = assigneeIdsByTask.get(task.getId());
            if (assigneeIds == null) {
                assigneeIds = new ArrayList<>();
            }
            items.add(toSummaryResponse(task, assigneeIds, memberNames));
        }
        return new TaskListResponse(items, makeCounts(items));
    }

    // ------------------------------------------------------------------
    // 업무 등록 (api-spec A25)
    // ------------------------------------------------------------------

    @Transactional
    public TaskDetailResponse createTask(Long teamId, Long userId, TaskCreateRequest request) {
        // 1. 팀 존재 확인
        if (!teamRepository.existsById(teamId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }
        // 2. 팀 소속 확인 (업무 등록은 팀 멤버 누구나 가능)
        if (membershipRepository.findByTeamIdAndUserId(teamId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
        }

        // 3. 입력 검사 (저장 전에 모두 끝낸다)
        String title = request.getTitle();
        if (title != null) {
            title = title.trim();
        }
        if (title == null || title.isEmpty() || title.codePointCount(0, title.length()) > MAX_TITLE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }

        String description = request.getDescription();
        if (description == null) {
            description = "";
        }
        if (description.codePointCount(0, description.length()) > MAX_DESCRIPTION_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }

        LocalDate dueDate = request.getDueDate();
        if (dueDate != null && (dueDate.isBefore(MIN_DUE_DATE) || dueDate.isAfter(MAX_DUE_DATE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }

        // 4. 담당자 검사: 중복은 한 명으로 합치고, 모두 이 팀 멤버여야 한다
        List<Long> assigneeIds = new ArrayList<>();
        if (request.getAssigneeUserIds() != null) {
            for (Long assigneeId : request.getAssigneeUserIds()) {
                if (assigneeId == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
                }
                if (!assigneeIds.contains(assigneeId)) {
                    assigneeIds.add(assigneeId);
                }
            }
        }
        if (assigneeIds.size() > MAX_ASSIGNEES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }
        for (Long assigneeId : assigneeIds) {
            if (membershipRepository.findByTeamIdAndUserId(teamId, assigneeId) == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ASSIGNEE_NOT_MEMBER");
            }
        }

        // 5. 업무 저장: 새 업무는 항상 TODO 상태이고, 만든 사람은 서버가 정한 사용자다
        Task task = new Task(null, teamId, title, description, dueDate, TaskStatus.TODO, userId, Instant.now());
        Task savedTask = taskRepository.save(task);

        // 6. 담당자 저장 (담당자가 없으면 저장할 행이 없다 = 미배정)
        for (Long assigneeId : assigneeIds) {
            taskAssigneeRepository.save(new TaskAssignee(savedTask.getId(), assigneeId, teamId));
        }

        // 7. 응답 변환
        return toDetailResponse(savedTask, assigneeIds, findMemberNames(teamId));
    }

    // ------------------------------------------------------------------
    // 상태 변경 (api-spec A27)
    // ------------------------------------------------------------------

    @Transactional
    public TaskDetailResponse changeStatus(Long teamId, Long userId, Long taskId, TaskStatusRequest request) {
        Task task = findTeamTaskForUpdate(teamId, userId, taskId);
        task.changeStatus(TaskStatus.valueOf(request.getStatus()));
        return toDetailResponse(task);
    }

    // ------------------------------------------------------------------
    // 업무 상세·수정·삭제 (api-spec A24, A26, A28)
    // ------------------------------------------------------------------

    public TaskDetailResponse getTask(Long teamId, Long userId, Long taskId) {
        return toDetailResponse(findTeamTask(teamId, userId, taskId));
    }

    @Transactional
    public TaskDetailResponse updateTask(Long teamId, Long userId, Long taskId, TaskUpdateRequest request) {
        Task task = findTeamTaskForUpdate(teamId, userId, taskId);

        // 검사를 모두 끝낸 뒤에 바꾼다
        String title = request.getTitle().trim();
        if (title.isEmpty() || title.codePointCount(0, title.length()) > MAX_TITLE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }
        String description = request.getDescription();
        if (description.codePointCount(0, description.length()) > MAX_DESCRIPTION_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }
        LocalDate dueDate = request.getDueDate();
        if (dueDate != null && (dueDate.isBefore(MIN_DUE_DATE) || dueDate.isAfter(MAX_DUE_DATE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }
        List<Long> assigneeIds = new ArrayList<>();
        for (Long assigneeId : request.getAssigneeUserIds()) {
            if (assigneeId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
            }
            if (membershipRepository.findByTeamIdAndUserId(teamId, assigneeId) == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ASSIGNEE_NOT_MEMBER");
            }
            if (!assigneeIds.contains(assigneeId)) {
                assigneeIds.add(assigneeId);
            }
        }

        task.update(title, description, dueDate);
        taskAssigneeRepository.deleteByTaskId(taskId);
        for (Long assigneeId : assigneeIds) {
            taskAssigneeRepository.save(new TaskAssignee(taskId, assigneeId, teamId));
        }
        return toDetailResponse(task);
    }

    @Transactional
    public void deleteTask(Long teamId, Long userId, Long taskId) {
        Task task = findTeamTaskForUpdate(teamId, userId, taskId);
        taskRepository.delete(task);   // 담당자 행은 DB가 함께 지운다
    }

    // ------------------------------------------------------------------
    // 조회·변환 도우미 (등록 메서드에서도 쓸 수 있다)
    // ------------------------------------------------------------------

    /** 팀과 소속을 확인하고 그 팀의 업무를 찾는다. 다른 팀의 업무는 없는 업무와 똑같이 응답한다. */
    private Task findTeamTask(Long teamId, Long userId, Long taskId) {
        requireTeamMember(teamId, userId);
        return requireTask(taskRepository.findByIdAndTeamId(taskId, teamId));
    }

    /** 잠금을 가장 먼저 잡아야 그 뒤의 조회가 앞선 변경의 결과를 본다. */
    private Task findTeamTaskForUpdate(Long teamId, Long userId, Long taskId) {
        Task task = taskRepository.findForUpdate(taskId, teamId);
        requireTeamMember(teamId, userId);
        return requireTask(task);
    }

    private Task requireTask(Task task) {
        if (task == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND");
        }
        return task;
    }

    private void requireTeamMember(Long teamId, Long userId) {
        if (!teamRepository.existsById(teamId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }
        if (membershipRepository.findByTeamIdAndUserId(teamId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
        }
    }

    private TaskDetailResponse toDetailResponse(Task task) {
        List<Long> assigneeIds = findAssigneeIdsByTask(task.getTeamId()).get(task.getId());
        if (assigneeIds == null) {
            assigneeIds = new ArrayList<>();
        }
        return toDetailResponse(task, assigneeIds, findMemberNames(task.getTeamId()));
    }

    /** 현재 팀 멤버의 userId -> 이름. 담당자와 만든 사람의 이름 표시에 쓴다. */
    private Map<Long, String> findMemberNames(Long teamId) {
        Map<Long, String> memberNames = new HashMap<>();
        List<Membership> memberships = membershipRepository.findByTeamId(teamId);
        for (Membership membership : memberships) {
            User user = userRepository.findById(membership.getUserId()).orElse(null);
            if (user != null) {
                memberNames.put(user.getId(), user.getName());
            }
        }
        return memberNames;
    }

    /** 업무 id -> 담당자 userId 목록. 담당자가 없는 업무는 키가 없다. */
    private Map<Long, List<Long>> findAssigneeIdsByTask(Long teamId) {
        Map<Long, List<Long>> assigneeIdsByTask = new HashMap<>();
        List<TaskAssignee> taskAssignees = taskAssigneeRepository.findByTeamId(teamId);
        for (TaskAssignee taskAssignee : taskAssignees) {
            List<Long> assigneeIds = assigneeIdsByTask.get(taskAssignee.getTaskId());
            if (assigneeIds == null) {
                assigneeIds = new ArrayList<>();
                assigneeIdsByTask.put(taskAssignee.getTaskId(), assigneeIds);
            }
            assigneeIds.add(taskAssignee.getUserId());
        }
        return assigneeIdsByTask;
    }

    private TaskSummaryResponse toSummaryResponse(Task task, List<Long> assigneeIds, Map<Long, String> memberNames) {
        return new TaskSummaryResponse(
                task.getId(),
                task.getTitle(),
                task.getDueDate(),
                task.getStatus(),
                calculateDeadlineState(task.getDueDate(), task.getStatus()),
                toAssigneeResponses(assigneeIds, memberNames),
                toCreatedByResponse(task, memberNames),
                task.getCreatedAt());
    }

    private TaskDetailResponse toDetailResponse(Task task, List<Long> assigneeIds, Map<Long, String> memberNames) {
        return new TaskDetailResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getDueDate(),
                task.getStatus(),
                calculateDeadlineState(task.getDueDate(), task.getStatus()),
                toAssigneeResponses(assigneeIds, memberNames),
                toCreatedByResponse(task, memberNames),
                task.getCreatedAt());
    }

    private List<AssigneeResponse> toAssigneeResponses(List<Long> assigneeIds, Map<Long, String> memberNames) {
        List<AssigneeResponse> result = new ArrayList<>();
        for (Long assigneeId : assigneeIds) {
            result.add(new AssigneeResponse(assigneeId, memberNames.get(assigneeId)));
        }
        return result;
    }

    /** 만든 사람이 지금 팀 멤버이면 이름을, 아니면 null을 돌려준다(화면이 "(탈퇴한 팀원)"으로 표시). */
    private CreatedByResponse toCreatedByResponse(Task task, Map<Long, String> memberNames) {
        Long creatorId = task.getCreatedByUserId();
        if (creatorId == null) {
            return new CreatedByResponse(null, null);
        }
        String name = memberNames.get(creatorId);
        if (name == null) {
            return new CreatedByResponse(null, null);
        }
        return new CreatedByResponse(creatorId, name);
    }

    /** 지연·임박 판정 (features F5-1). 오늘은 한국 시간(KST) 날짜다. */
    private DeadlineState calculateDeadlineState(LocalDate dueDate, TaskStatus status) {
        if (dueDate == null || status == TaskStatus.DONE) {
            return DeadlineState.NONE;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(KST), dueDate);
        if (days < 0) {
            return DeadlineState.LATE;   // 마감일 다음 날부터
        }
        if (days <= SOON_DAYS) {
            return DeadlineState.SOON;   // 마감 3일 전부터 당일까지
        }
        return DeadlineState.NONE;
    }

    private TaskCountsResponse makeCounts(List<TaskSummaryResponse> items) {
        int todo = 0;
        int inProgress = 0;
        int done = 0;
        int late = 0;
        int soon = 0;
        int unassigned = 0;
        for (TaskSummaryResponse item : items) {
            if (item.getStatus() == TaskStatus.TODO) {
                todo++;
            } else if (item.getStatus() == TaskStatus.IN_PROGRESS) {
                inProgress++;
            } else {
                done++;
            }
            if (item.getDeadlineState() == DeadlineState.LATE) {
                late++;
            }
            if (item.getDeadlineState() == DeadlineState.SOON) {
                soon++;
            }
            if (item.getAssignees().isEmpty()) {
                unassigned++;   // 상태와 무관하게 센다 (api-spec A23)
            }
        }
        return new TaskCountsResponse(items.size(), todo, inProgress, done, late, soon, unassigned);
    }
}
