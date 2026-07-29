package com.marta.onboarding.dto.task;

import com.marta.onboarding.domain.enums.TaskStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class TaskResponse {

    private UUID id;
    private UUID caseId;
    private String caseNumber;
    private String internName;
    private String title;
    private String description;
    private TaskStatus status;
    private Instant dueDate;
    private Instant completedAt;
    private Instant createdAt;
}
