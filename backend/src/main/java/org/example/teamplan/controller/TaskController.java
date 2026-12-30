package org.example.teamplan.controller;

import org.example.teamplan.dto.TaskCreateRequest;
import org.example.teamplan.dto.TaskDetailResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.dto.TaskStatusRequest;
import org.example.teamplan.dto.TaskUpdateRequest;
import org.example.teamplan.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

    private final TaskService taskService;

    @GetMapping("/api/teams/{teamId}/tasks")
    public ResponseEntity<TaskListResponse> getTaskList(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable Long teamId) {
        TaskListResponse response = taskService.getTaskList(teamId, userIdOf(jwt));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/api/teams/{teamId}/tasks")
    public ResponseEntity<TaskDetailResponse> createTask(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable Long teamId,
                                                         @Valid @RequestBody TaskCreateRequest request) {
        TaskDetailResponse response = taskService.createTask(teamId, userIdOf(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/teams/{teamId}/tasks/{taskId}")
    public ResponseEntity<TaskDetailResponse> getTask(@AuthenticationPrincipal Jwt jwt,
                                                      @PathVariable Long teamId, @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTask(teamId, userIdOf(jwt), taskId));
    }

    @PutMapping("/api/teams/{teamId}/tasks/{taskId}")
    public ResponseEntity<TaskDetailResponse> updateTask(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable Long teamId,
                                                         @PathVariable Long taskId,
                                                         @Valid @RequestBody TaskUpdateRequest request) {
        return ResponseEntity.ok(taskService.updateTask(teamId, userIdOf(jwt), taskId, request));
    }

    @DeleteMapping("/api/teams/{teamId}/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable Long teamId, @PathVariable Long taskId) {
        taskService.deleteTask(teamId, userIdOf(jwt), taskId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/teams/{teamId}/tasks/{taskId}/status")
    public ResponseEntity<TaskDetailResponse> changeStatus(@AuthenticationPrincipal Jwt jwt,
                                                           @PathVariable Long teamId,
                                                           @PathVariable Long taskId,
                                                           @Valid @RequestBody TaskStatusRequest request) {
        TaskDetailResponse response = taskService.changeStatus(teamId, userIdOf(jwt), taskId, request);
        return ResponseEntity.ok(response);
    }

    /** 검증을 통과한 토큰의 sub가 회원 ID다. */
    private Long userIdOf(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
