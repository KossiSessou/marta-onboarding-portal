package com.marta.onboarding.domain.enums;

/**
 * Antivirus seam. §8 defers the scanner itself: "Keep the enum and the PENDING default so the
 * seam exists. No scanner in v1." Nothing transitions off PENDING yet.
 */
public enum ScanStatus {
    PENDING,
    CLEAN,
    INFECTED,
    FAILED
}
