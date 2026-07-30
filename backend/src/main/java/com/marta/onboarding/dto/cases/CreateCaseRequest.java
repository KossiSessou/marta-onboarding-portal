package com.marta.onboarding.dto.cases;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * What HR records at §1 Stage 1, when a signed offer comes back by email.
 *
 * No `priority` — that was ticket-think, and §1–§6 never mention it. No due date either:
 * BR-03 says deadlines are derived from internshipStartDate, never typed.
 */
@Data
public class CreateCaseRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "Intern ID is required")
    private UUID internId;

    /** Optional — cohorts are deferred (§8). */
    private UUID cohortId;

    private String school;

    private String department;

    /** BR-03: the anchor every derived deadline hangs off. */
    @NotNull(message = "Internship start date is required")
    private LocalDate internshipStartDate;

    private LocalDate internshipEndDate;

    /** The assigned supervisor, "if any" per §1 Stage 1. */
    private UUID pocUserId;

    /** BR-01: a case exists only after HR records offer acceptance. */
    @NotNull(message = "Offer accepted date is required")
    private Instant offerAcceptedAt;
}
