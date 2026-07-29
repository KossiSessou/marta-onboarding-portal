package com.marta.onboarding.controller;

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

import java.util.List;
import java.util.UUID;

/**
 * Top-level task endpoints (not nested under /cases/{caseId}).
 * Used by Queue page and general task views.
 * Management roles (HR, SD, Admin, POC) see ALL tasks;
 * Interns see only their assigned tasks.
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks (global)", description = "Assignment-scoped task operations")
public class GlobalTaskController {

    private final TaskService taskService;
    private final Authorizer authorizer;

    @GetMapping("/upcoming")
    @Operation(summary = "List upcoming tasks")
    public ResponseEntity<List<TaskResponse>> upcoming(
            @RequestParam(defaultValue = "30") int days) {
        if (!authorizer.isIntern()) {
            return ResponseEntity.ok(taskService.findAllUpcoming(days));
        }
        return ResponseEntity.ok(taskService.findUpcomingAssignedTo(authorizer.currentUserId(), days));
    }

    @GetMapping("/overdue")
    @Operation(summary = "List overdue tasks")
    public ResponseEntity<List<TaskResponse>> overdue() {
        if (!authorizer.isIntern()) {
            return ResponseEntity.ok(taskService.findAllOverdue());
        }
        return ResponseEntity.ok(taskService.findOverdueAssignedTo(authorizer.currentUserId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a task by ID")
    public ResponseEntity<TaskResponse> getById(@PathVariable UUID id) {
        UUID caseId = authorizer.caseIdOfTask(id);
        authorizer.require(Action.TASK_VIEW, caseId);
        return ResponseEntity.ok(taskService.getById(id));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a task")
    public ResponseEntity<TaskResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTaskRequest request) {
        UUID caseId = authorizer.caseIdOfTask(id);
        authorizer.require(Action.TASK_UPDATE, caseId);
        return ResponseEntity.ok(taskService.update(id, request));
    }
}
