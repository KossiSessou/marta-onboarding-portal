package com.marta.onboarding.dto.task;

import com.marta.onboarding.domain.enums.TaskStatus;
import lombok.Data;

import java.time.Instant;

@Data
public class UpdateTaskRequest {

    private String title;
    private String description;
    private TaskStatus status;

    /** §4: the Service Desk queue carries a notes field. */
    private String notes;

    private Instant dueDate;
}
