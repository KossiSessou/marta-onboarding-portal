package com.marta.onboarding.dto.form;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateFormRequest {

    @NotBlank(message = "Form type is required")
    private String formType;

    @NotBlank(message = "Title is required")
    private String title;

    private String data;
}
