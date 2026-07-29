package com.marta.onboarding.dto.onboardingdate;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Data
@Builder
public class OnboardingDateSelectionResponse {
    private UUID id;
    private UUID caseId;
    private UUID optionId;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String location;
    private Instant selectedAt;
    private String selectedByName;
}
