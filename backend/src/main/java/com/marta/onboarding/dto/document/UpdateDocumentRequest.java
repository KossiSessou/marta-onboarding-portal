package com.marta.onboarding.dto.document;

import lombok.Data;

@Data
public class UpdateDocumentRequest {

    private Boolean received;
    private Boolean approved;
    private String notes;
}
