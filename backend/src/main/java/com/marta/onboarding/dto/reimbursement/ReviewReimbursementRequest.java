package com.marta.onboarding.dto.reimbursement;

import com.marta.onboarding.domain.enums.ReimbursementStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewReimbursementRequest {

    @NotNull(message = "Status is required")
    private ReimbursementStatus status;

    private String notes;
}
