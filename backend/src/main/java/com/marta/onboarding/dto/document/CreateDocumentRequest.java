package com.marta.onboarding.dto.document;

import com.marta.onboarding.domain.enums.DocumentDirection;
import com.marta.onboarding.domain.enums.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateDocumentRequest {

    @NotNull(message = "Document type is required")
    private DocumentType type;

    @NotBlank(message = "Label is required")
    private String label;

    @NotNull(message = "Direction is required")
    private DocumentDirection direction;

    private boolean required = true;
}
