package com.marta.onboarding.dto.orientation;

import com.marta.onboarding.domain.enums.OrientationStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class OrientationResponse {

    private UUID id;
    private UUID caseId;
    private String caseNumber;
    private UUID internId;
    private String internName;
    private UUID cohortId;
    private String cohortName;
    private OrientationStatus status;
    private Instant orientationDate;
    private boolean photoTaken;
    private boolean badgeIssued;
    private boolean laptopIssued;
    private boolean credentialsProvisioned;
    private Instant completedAt;
}
