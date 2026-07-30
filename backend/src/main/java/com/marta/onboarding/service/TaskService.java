package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.TaskStatus;
import com.marta.onboarding.dto.task.CreateTaskRequest;
import com.marta.onboarding.dto.task.TaskResponse;
import com.marta.onboarding.dto.task.UpdateTaskRequest;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final CaseRepository caseRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<TaskResponse> listByCase(UUID caseId) {
        return taskRepository.findByCaseId(caseId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getById(UUID id) {
        Task task = taskRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        return toResponse(task);
    }

    @Transactional
    public TaskResponse create(UUID caseId, CreateTaskRequest request) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        Task task = Task.builder()
            .caseEntity(caseEntity)
            .title(request.getTitle())
            .description(request.getDescription())
            .ownerRole(request.getOwnerRole() != null ? request.getOwnerRole() : Role.INTERN)
            .dueDate(request.getDueDate())
            .build();

        return toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse update(UUID id, UpdateTaskRequest request) {
        Task task = taskRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));

        if (request.getTitle() != null) task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        TaskStatus statusBefore = task.getStatus();

        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
            // Moving off COMPLETED must clear the timestamp, or a reopened step keeps
            // claiming it finished.
            task.setCompletedAt(request.getStatus() == TaskStatus.COMPLETED ? Instant.now() : null);
        }
        if (request.getNotes() != null) task.setNotes(request.getNotes());
        if (request.getDueDate() != null) task.setDueDate(request.getDueDate());

        Task saved = taskRepository.save(task);

        // BR-11. This is the row that answers "who marked the laptop request done, and when?"
        if (request.getStatus() != null && request.getStatus() != statusBefore) {
            auditService.record("TASK_STATUS_CHANGED", "Task", saved.getId(),
                saved.getCaseEntity().getId(),
                (saved.getCode() != null ? saved.getCode() : saved.getTitle())
                    + ": " + statusBefore + " → " + request.getStatus(),
                AuditService.change("status", statusBefore, request.getStatus()));
        }

        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        if (!taskRepository.existsById(id)) {
            throw new ResourceNotFoundException("Task", "id", id);
        }
        taskRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findOverdue() {
        return taskRepository.findOverdueTasks(Instant.now()).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findUpcoming(int daysAhead) {
        Instant now = Instant.now();
        Instant deadline = now.plusSeconds(daysAhead * 86400L);
        return taskRepository.findUpcomingTasks(now, deadline).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findUpcomingAssignedTo(UUID userId, int daysAhead) {
        Instant now = Instant.now();
        Instant deadline = now.plusSeconds(daysAhead * 86400L);
        return taskRepository.findUpcomingAssignedToUser(userId, now, deadline).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findOverdueAssignedTo(UUID userId) {
        return taskRepository.findOverdueAssignedToUser(userId, Instant.now()).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findUpcomingForIntern(UUID internId, int daysAhead) {
        Instant now = Instant.now();
        Instant deadline = now.plusSeconds(daysAhead * 86400L);
        return taskRepository.findUpcomingForIntern(internId, now, deadline).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findOverdueForIntern(UUID internId) {
        return taskRepository.findOverdueForIntern(internId, Instant.now()).stream()
            .map(this::toResponse)
            .toList();
    }

    /** §4: the Service Desk queue, scoped to the steps that role actually owns. */
    @Transactional(readOnly = true)
    public List<TaskResponse> findUpcomingByOwnerRole(Role ownerRole, int daysAhead) {
        Instant now = Instant.now();
        Instant deadline = now.plusSeconds(daysAhead * 86400L);
        return taskRepository.findUpcomingByOwnerRole(ownerRole, now, deadline).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findOverdueByOwnerRole(Role ownerRole) {
        return taskRepository.findOverdueByOwnerRole(ownerRole, Instant.now()).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAllUpcoming(int daysAhead) {
        Instant now = Instant.now();
        Instant deadline = now.plusSeconds(daysAhead * 86400L);
        return taskRepository.findAllUpcoming(now, deadline).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAllOverdue() {
        return taskRepository.findAllOverdue(Instant.now()).stream()
            .map(this::toResponse)
            .toList();
    }

    private TaskResponse toResponse(Task t) {
        var c = t.getCaseEntity();
        return TaskResponse.builder()
            .id(t.getId())
            .caseId(c.getId())
            .caseNumber(c.getCaseNumber())
            .internName(c.getIntern() != null ? c.getIntern().getName() : null)
            .code(t.getCode())
            .title(t.getTitle())
            .description(t.getDescription())
            // §10 #5: any role opening a case must see who is holding it up.
            .ownerRole(t.getOwnerRole())
            .status(t.getStatus())
            .blocking(t.isBlocking())
            .waived(t.isWaived())
            .waivedReason(t.getWaivedReason())
            .notes(t.getNotes())
            .dueDate(t.getDueDate())
            .completedAt(t.getCompletedAt())
            .createdAt(t.getCreatedAt())
            .build();
    }
}
