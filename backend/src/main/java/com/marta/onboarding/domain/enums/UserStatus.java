package com.marta.onboarding.domain.enums;

/**
 * Account lifecycle (§7.1: "INVITED → ACTIVE").
 *
 * Replaces a boolean `active` plus a null-password sentinel, which could not distinguish
 * "invited, hasn't set a password" from "disabled" — so UserService set active=true for
 * everyone at creation and the admin UI's Pending state was unreachable.
 */
public enum UserStatus {
    /** Account created, activation code issued, password not yet set. */
    INVITED,
    ACTIVE,
    /** Deliberately deactivated. Cannot log in; not eligible for reactivation by code. */
    DISABLED
}
