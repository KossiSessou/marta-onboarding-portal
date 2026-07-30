package com.marta.onboarding.dto.audit;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class AuditLogResponse {

    private UUID id;
    private Instant occurredAt;
    private String actorEmail;
    private String actorRole;
    private String action;
    private String entityType;
    private UUID entityId;
    private UUID caseId;
    private String summary;
    private Map<String, Object> details;
}
