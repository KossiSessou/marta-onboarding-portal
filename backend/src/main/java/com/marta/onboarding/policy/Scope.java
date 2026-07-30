package com.marta.onboarding.policy;

/**
 * How wide a role's grant on an action is — the {@code O} / {@code A} / {@code ✓} / {@code —}
 * column values in specs.md §3.
 */
public enum Scope {
    /** {@code —} — never permitted. */
    NONE,
    /** {@code O} — own case only. */
    OWN,
    /** {@code A} — assigned cases only. */
    ASSIGNED,
    /** {@code ✓} — all cases. */
    ALL;

    public boolean granted() {
        return this != NONE;
    }
}
