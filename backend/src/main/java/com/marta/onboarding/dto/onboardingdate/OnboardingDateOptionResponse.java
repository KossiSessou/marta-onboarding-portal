package com.marta.onboarding.dto.onboardingdate;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Data
@Builder
public class OnboardingDateOptionResponse {
    private UUID id;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String location;
    private int capacity;
    private int selectedCount;
    private boolean isPublished;
    private Instant createdAt;
}
