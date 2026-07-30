package com.marta.onboarding.dto.document;

import com.marta.onboarding.domain.enums.DocumentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * HR's verdict on an uploaded document.
 *
 * `comment` is mandatory for REJECTED and CORRECTION_REQUESTED (§7). It is validated in the
 * service rather than here, because the requirement is conditional on `status`.
 */
@Data
public class ReviewDocumentRequest {

    @NotNull(message = "A review decision is required")
    private DocumentStatus status;

    private String comment;

    /** Set server-side from the authenticated principal, not accepted from the client. */
    private UUID reviewerUserId;
}
