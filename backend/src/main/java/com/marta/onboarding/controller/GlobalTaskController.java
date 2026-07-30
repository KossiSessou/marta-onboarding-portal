package com.marta.onboarding.controller;

import com.marta.onboarding.domain.enums.Role;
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
 * Top-level task endpoints (not nested under /cases/{caseId}). Backs the Service Desk queue.
 *
 * Scoped per role, per §3. This previously returned every task in the system to any
 * non-intern — leaking every intern's name and step list to POC, who is limited to assigned
 * cases — while the intern branch queried case_assignments, a table interns are never in, so
 * it always came back empty.
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks (global)", description = "Assignment-scoped task operations")
public class GlobalTaskController {

    private final TaskService taskService;
    private final Authorizer authorizer;

    @GetMapping("/upcoming")
    @Operation(summary = "List upcoming tasks visible to the current user")
    public ResponseEntity<List<TaskResponse>> upcoming(
            @RequestParam(defaultValue = "30") int days) {
        UUID me = authorizer.currentUserId();
        return ResponseEntity.ok(switch (authorizer.currentRole()) {
            case HR, ADMIN     -> taskService.findAllUpcoming(days);
            case SERVICE_DESK  -> taskService.findUpcomingByOwnerRole(Role.SERVICE_DESK, days);
            case POC           -> taskService.findUpcomingAssignedTo(me, days);
            case INTERN        -> taskService.findUpcomingForIntern(me, days);
        });
    }

    @GetMapping("/overdue")
    @Operation(summary = "List overdue tasks visible to the current user")
    public ResponseEntity<List<TaskResponse>> overdue() {
        UUID me = authorizer.currentUserId();
        return ResponseEntity.ok(switch (authorizer.currentRole()) {
            case HR, ADMIN     -> taskService.findAllOverdue();
            case SERVICE_DESK  -> taskService.findOverdueByOwnerRole(Role.SERVICE_DESK);
            case POC           -> taskService.findOverdueAssignedTo(me);
            case INTERN        -> taskService.findOverdueForIntern(me);
        });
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
        // Owner-aware: Service Desk may clear SERVICE_DESK steps, POC their own prep steps on
        // assigned cases, HR/ADMIN anything. This is where MARK_SETUP / MARK_PREP live.
        authorizer.requireTaskUpdate(id);
        return ResponseEntity.ok(taskService.update(id, request));
    }
}
