package com.marta.onboarding.domain.enums;

/**
 * The document review cycle (§5.4, carried forward by §7).
 *
 * Replaces a pair of booleans (received, approved) that could not express rejection at all:
 * approved=false meant both "rejected" and "nobody has looked yet".
 */
public enum DocumentStatus {
    /** Placeholder created by HR; the intern has not uploaded a file yet. */
    PENDING_UPLOAD,
    /** Uploaded, awaiting HR review. */
    UNDER_REVIEW,
    APPROVED,
    /** Wrong document, or unusable. Requires a review comment. */
    REJECTED,
    /** Right document, needs a fix. Requires a review comment. */
    CORRECTION_REQUESTED
}
