package com.marta.onboarding.domain.enums;

public enum TaskStatus {
    NOT_STARTED,
    IN_PROGRESS,
    /** Owner is stuck on something external. Offered by the Service Desk queue (§4). */
    BLOCKED,
    COMPLETED
}
