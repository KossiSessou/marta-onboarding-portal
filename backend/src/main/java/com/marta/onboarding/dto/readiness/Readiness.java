package com.marta.onboarding.dto.readiness;

import java.util.List;

/**
 * Is this intern ready, and if not, what exactly is outstanding?
 *
 * §10 #6: "When a case is not ready, the UI names the specific blockers rather than showing a
 * percentage." §7 calls readiness "the feature that answers 'is this intern ready?' — the problem
 * the product exists to solve."
 *
 * There was no readiness computation anywhere. What existed instead was three hand-rolled
 * percentages in three screens, each counting something different, and a pair of booleans on
 * CaseResponse that conflated "uploaded" with "approved".
 *
 * `percentComplete` is included only as a coarse progress hint for a bar; the blocker list is the
 * answer. A caller should never render the number in place of the list.
 */
public record Readiness(
    boolean ready,
    int percentComplete,
    List<Blocker> blockers
) {
    /** Everything BR-07 requires is done. */
    public static Readiness readyNow(int percent) {
        return new Readiness(true, percent, List.of());
    }
}
