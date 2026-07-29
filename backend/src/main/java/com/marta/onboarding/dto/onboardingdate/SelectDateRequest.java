package com.marta.onboarding.dto.onboardingdate;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class SelectDateRequest {
    @NotNull(message = "Option ID is required")
    private UUID optionId;
}
