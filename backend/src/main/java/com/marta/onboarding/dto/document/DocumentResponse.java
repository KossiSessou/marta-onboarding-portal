package com.marta.onboarding.dto.document;

import com.marta.onboarding.domain.enums.DocumentDirection;
import com.marta.onboarding.domain.enums.DocumentType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class DocumentResponse {

    private UUID id;
    private UUID caseId;
    private DocumentType type;
    private String label;
    private DocumentDirection direction;
    private String storageKey;
    private String mimeType;
    private Long fileSize;
    private boolean required;
    private boolean received;
    private boolean approved;
    private String notes;
    private Instant createdAt;
}
