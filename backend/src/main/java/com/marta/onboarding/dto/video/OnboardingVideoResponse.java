package com.marta.onboarding.dto.video;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class OnboardingVideoResponse {
    private UUID id;
    private String code;
    private String title;
    private String description;
    private String url;
    private Integer durationSeconds;
    private boolean isRequired;
    private int sortOrder;
    private boolean isWatched;
    private Instant completedAt;
    private int lastPositionSeconds;
}
