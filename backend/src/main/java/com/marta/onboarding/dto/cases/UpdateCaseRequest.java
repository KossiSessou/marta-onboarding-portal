package com.marta.onboarding.dto.cases;

import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.Priority;
import lombok.Data;

import java.time.Instant;

@Data
public class UpdateCaseRequest {

    private String title;
    private String description;
    private CaseStatus status;
    private Priority priority;
    private Instant dueDate;
}
