package com.marta.onboarding.controller;

import com.marta.onboarding.dto.task.CreateTaskRequest;
import com.marta.onboarding.dto.task.TaskResponse;
import com.marta.onboarding.dto.task.UpdateTaskRequest;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases/{caseId}/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "Task management within cases")
public class TaskController {

    private final TaskService taskService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List tasks for a case")
    public ResponseEntity<List<TaskResponse>> list(@PathVariable UUID caseId) {
        authorizer.require(Action.CASE_VIEW_PROGRESS, caseId);
        return ResponseEntity.ok(taskService.listByCase(caseId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get task by ID")
    public ResponseEntity<TaskResponse> getById(@PathVariable UUID id) {
        UUID actualCaseId = authorizer.caseIdOfTask(id);
        authorizer.require(Action.TASK_VIEW, actualCaseId);
        return ResponseEntity.ok(taskService.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a task in a case")
    public ResponseEntity<TaskResponse> create(
            @PathVariable UUID caseId,
            @Valid @RequestBody CreateTaskRequest request) {
        authorizer.require(Action.TASK_CREATE, caseId);
        TaskResponse response = taskService.create(caseId, request);
        return ResponseEntity.created(URI.create("/api/tasks/" + response.getId())).body(response);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a task")
    public ResponseEntity<TaskResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateTaskRequest request) {
        UUID caseId = authorizer.caseIdOfTask(id);
        authorizer.require(Action.TASK_UPDATE, caseId);
        return ResponseEntity.ok(taskService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a task")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        UUID caseId = authorizer.caseIdOfTask(id);
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        taskService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
