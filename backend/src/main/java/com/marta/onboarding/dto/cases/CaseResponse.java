package com.marta.onboarding.dto.cases;

import com.marta.onboarding.domain.enums.CaseStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
public class CaseResponse {

    private UUID id;
    private String caseNumber;
    private String title;
    private String description;
    private CaseStatus status;
    private UUID internId;
    private String internName;
    private UUID cohortId;
    private String cohortName;
    private boolean isTemplate;

    // §1 Stage 1 / §4 HR case table: Intern / Department / Start Date / Phase
    private String school;
    private String department;
    private LocalDate internshipStartDate;
    private LocalDate internshipEndDate;
    private UUID pocUserId;
    private String pocName;
    private String pocEmail;

    private Instant dueDate;
    private Instant offerAcceptedAt;
    private Instant completedAt;
    private Instant createdAt;

    /** BR-07 / §10 #6: named blockers. Prefer this over the coarse counters below. */
    private com.marta.onboarding.dto.readiness.Readiness readiness;

    // Progress
    private int totalTasks;
    private int completedTasks;
    private int totalDocuments;
    private int approvedDocuments;
    private int totalSignatures;
    private int signedSignatures;
    private boolean allDocumentsApproved;
    private boolean allTasksCompleted;
}
