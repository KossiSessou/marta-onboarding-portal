package com.marta.onboarding.dto.cases;

import com.marta.onboarding.domain.enums.CaseStatus;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

/**
 * §3 "Edit internship dates / POC" is an HR capability, so those are the fields that matter
 * here. Changing internshipStartDate re-derives every open item's deadline (§7.2).
 */
@Data
public class UpdateCaseRequest {

    private String title;
    private String description;
    private CaseStatus status;

    private String school;
    private String department;
    private LocalDate internshipStartDate;
    private LocalDate internshipEndDate;
    private UUID pocUserId;
}
