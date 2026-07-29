package com.marta.onboarding.dto.cases;

import com.marta.onboarding.domain.enums.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class CreateCaseRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "Priority is required")
    private Priority priority;

    @NotNull(message = "Intern ID is required")
    private UUID internId;

    @NotNull(message = "Cohort ID is required")
    private UUID cohortId;

    private Instant dueDate;

    @NotNull(message = "Offer accepted date is required")
    private Instant offerAcceptedAt;
}
