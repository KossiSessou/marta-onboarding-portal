package com.marta.onboarding.dto.orientation;

import lombok.Data;

@Data
public class UpdateOrientationRequest {

    private Boolean photoTaken;
    private Boolean badgeIssued;
    private Boolean laptopIssued;
    private Boolean credentialsProvisioned;
}
