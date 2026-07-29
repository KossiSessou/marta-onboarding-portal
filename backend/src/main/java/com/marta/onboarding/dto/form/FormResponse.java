package com.marta.onboarding.dto.form;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class FormResponse {

    private UUID id;
    private UUID caseId;
    private String formType;
    private String title;
    private String data;
    private boolean completed;
    private Instant createdAt;
}
