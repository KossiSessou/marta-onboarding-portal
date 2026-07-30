package com.marta.onboarding.dto.readiness;

import com.marta.onboarding.domain.enums.Role;

import java.time.LocalDate;

/**
 * One named reason a case is not ready.
 *
 * `owner` is the point: §10 #5 requires any role to see "exactly which step the intern is on and
 * who is holding it up". A blocker nobody owns is not actionable.
 */
public record Blocker(
    /** Stable identifier, e.g. DOCUMENT:ENROLLMENT_VERIFICATION or STEP:IT_REQUEST_LAPTOP. */
    String code,
    /** Human-readable, ready to render. */
    String label,
    /** What kind of thing is outstanding — lets the UI group without parsing `code`. */
    BlockerKind kind,
    /** Who needs to act. */
    Role owner,
    LocalDate dueDate,
    boolean overdue
) {
    public enum BlockerKind {
        SETUP_STEP,
        DOCUMENT,
        FORM,
        SIGNATURE,
        VIDEO,
        ONBOARDING_DATE
    }
}
