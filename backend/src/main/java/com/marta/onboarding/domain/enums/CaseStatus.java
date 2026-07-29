package com.marta.onboarding.domain.enums;

/**
 * Phase-based case statuses per specs.md §1 canonical flow.
 * Cases advance through these phases; WITHDRAWN is reachable from any non-terminal state.
 */
public enum CaseStatus {
    OFFER_ACCEPTED,
    DOCUMENTS,
    TECH_PREP,
    ORIENTATION_SCHEDULED,
    ORIENTATION_COMPLETE,
    COMPLETE,
    WITHDRAWN
}
