package com.marta.onboarding.dto.signature;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SignRequest {

    @NotBlank(message = "Typed name is required for attestation")
    private String typedName;
}
