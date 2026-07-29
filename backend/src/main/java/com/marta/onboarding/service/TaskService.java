package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Task;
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
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
            if (request.getStatus() == TaskStatus.COMPLETED) {
                task.setCompletedAt(Instant.now());
            }
        }
        if (request.getDueDate() != null) task.setDueDate(request.getDueDate());

        return toResponse(taskRepository.save(task));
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
            .title(t.getTitle())
            .description(t.getDescription())
            .status(t.getStatus())
            .dueDate(t.getDueDate())
            .completedAt(t.getCompletedAt())
            .createdAt(t.getCreatedAt())
            .build();
    }
}
