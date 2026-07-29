package com.marta.onboarding.dto.cases;

import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.Priority;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class CaseResponse {

    private UUID id;
    private String caseNumber;
    private String title;
    private String description;
    private CaseStatus status;
    private Priority priority;
    private UUID internId;
    private String internName;
    private UUID cohortId;
    private String cohortName;
    private boolean isTemplate;
    private Instant dueDate;
    private Instant offerAcceptedAt;
    private Instant completedAt;
    private Instant createdAt;

    // Progress
    private int totalTasks;
    private int completedTasks;
    private int totalDocuments;
    private int receivedDocuments;
    private int totalSignatures;
    private int signedSignatures;
    private boolean allDocumentsReceived;
    private boolean allTasksCompleted;
}
