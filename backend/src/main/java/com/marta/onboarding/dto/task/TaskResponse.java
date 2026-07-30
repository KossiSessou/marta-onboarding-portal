package com.marta.onboarding.dto.task;

import com.marta.onboarding.domain.enums.Role;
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

    /** Stable step identity (§5.5), e.g. IT_REQUEST_LAPTOP. Null for ad-hoc tasks. */
    private String code;

    private String title;
    private String description;

    /** Who owns this step — the answer to "who is holding it up?" (§10 #5). */
    private Role ownerRole;

    private TaskStatus status;
    private boolean blocking;
    private boolean waived;
    private String waivedReason;
    private String notes;

    private Instant dueDate;
    private Instant completedAt;
    private Instant createdAt;
}
