package com.marta.onboarding.domain.enums;

/**
 * Delivery state of a notification row (§7: "Row first, worker sends").
 *
 * Notifications are written in-transaction with the state change that caused them and
 * delivered separately, so a mail outage cannot roll back business data — and cannot silently
 * lose the message either, which is what happened when EmailService failures were caught and
 * logged inside NotificationService.
 */
public enum NotificationStatus {
    /** Written, not yet delivered. */
    PENDING,
    SENT,
    /** Retries exhausted. Visible in the Admin delivery log (§4). */
    FAILED,
    /** Deliberately not sent — e.g. the case was withdrawn before the send (BR-10). */
    SUPPRESSED
}
