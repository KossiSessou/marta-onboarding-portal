package com.marta.onboarding.dto.document;

import com.marta.onboarding.domain.enums.DocumentDirection;
import com.marta.onboarding.domain.enums.DocumentStatus;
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
    private String caseNumber;
    private String internName;
    private DocumentType type;
    private String label;
    private DocumentDirection direction;

    private DocumentStatus status;
    private int version;

    /**
     * Whether a file is attached. `storageKey` is deliberately no longer exposed — §7 forbids
     * direct storage URLs, so downloads must go through the authorized endpoint.
     */
    private boolean hasFile;

    private String mimeType;
    private Long fileSize;
    private String originalFilename;

    private boolean required;

    private String reviewComment;
    private String reviewedByName;
    private Instant reviewedAt;

    private String notes;
    private Instant createdAt;
}
