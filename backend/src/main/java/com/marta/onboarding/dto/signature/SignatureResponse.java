package com.marta.onboarding.dto.signature;

import com.marta.onboarding.domain.enums.SignatureType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class SignatureResponse {

    private UUID id;
    private UUID caseId;
    private SignatureType signatureType;
    private String signerName;
    private boolean signed;
    private Instant signedAt;
    private String typedName;
    private String documentUrl;
}
