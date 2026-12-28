package org.example.teamplan.controller;

import org.example.teamplan.dto.TaskCreateRequest;
import org.example.teamplan.dto.TaskDetailResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.dto.TaskStatusRequest;
import org.example.teamplan.dto.TaskUpdateRequest;
import org.example.teamplan.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class TaskController {

    // TODO: 로그인(세션) 구현 단계에서 로그인한 사용자로 바꾼다. 지금은 서버가 정한 개발용 사용자(김지우)다.
    // 요청에서는 사용자나 권한을 지정할 수 없다.
    private static final Long DEV_USER_ID = 1L;

    private final TaskService taskService;

    @GetMapping("/api/teams/{teamId}/tasks")
    public ResponseEntity<TaskListResponse> getTaskList(@PathVariable Long teamId) {
        TaskListResponse response = taskService.getTaskList(teamId, DEV_USER_ID);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/api/teams/{teamId}/tasks")
    public ResponseEntity<TaskDetailResponse> createTask(@PathVariable Long teamId,
                                                         @Valid @RequestBody TaskCreateRequest request) {
        TaskDetailResponse response = taskService.createTask(teamId, DEV_USER_ID, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/teams/{teamId}/tasks/{taskId}")
    public ResponseEntity<TaskDetailResponse> getTask(@PathVariable Long teamId, @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTask(teamId, DEV_USER_ID, taskId));
    }

    @PutMapping("/api/teams/{teamId}/tasks/{taskId}")
    public ResponseEntity<TaskDetailResponse> updateTask(@PathVariable Long teamId,
                                                         @PathVariable Long taskId,
                                                         @Valid @RequestBody TaskUpdateRequest request) {
        return ResponseEntity.ok(taskService.updateTask(teamId, DEV_USER_ID, taskId, request));
    }

    @DeleteMapping("/api/teams/{teamId}/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long teamId, @PathVariable Long taskId) {
        taskService.deleteTask(teamId, DEV_USER_ID, taskId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/teams/{teamId}/tasks/{taskId}/status")
    public ResponseEntity<TaskDetailResponse> changeStatus(@PathVariable Long teamId,
                                                           @PathVariable Long taskId,
                                                           @Valid @RequestBody TaskStatusRequest request) {
        TaskDetailResponse response = taskService.changeStatus(teamId, DEV_USER_ID, taskId, request);
        return ResponseEntity.ok(response);
    }
}
