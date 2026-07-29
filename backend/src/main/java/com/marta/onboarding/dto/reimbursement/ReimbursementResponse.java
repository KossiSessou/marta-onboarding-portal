package com.marta.onboarding.dto.reimbursement;

import com.marta.onboarding.domain.enums.ReimbursementStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class ReimbursementResponse {

    private UUID id;
    private UUID caseId;
    private UUID internId;
    private ReimbursementStatus status;
    private BigDecimal amount;
    private String description;
    private String receiptStorageKey;
    private String reviewedBy;
    private Instant reviewedAt;
    private Instant createdAt;
}
