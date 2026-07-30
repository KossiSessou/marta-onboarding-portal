package com.marta.onboarding.dto.task;

import com.marta.onboarding.domain.enums.Role;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

@Data
public class CreateTaskRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    /** Defaults to INTERN when omitted. */
    private Role ownerRole;

    private Instant dueDate;
}
