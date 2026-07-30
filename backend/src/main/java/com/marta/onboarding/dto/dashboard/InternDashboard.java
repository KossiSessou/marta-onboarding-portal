package com.marta.onboarding.dto.dashboard;

import com.marta.onboarding.dto.readiness.Readiness;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

/**
 * The intern's landing summary.
 *
 * Deliberately thin: /onboarding is "the main screen of the product" per §4, and duplicating it
 * here would mean two places to keep correct. This answers "what now?" and links onward.
 *
 * `type` is an explicit discriminator. The frontend used to sniff for the presence of `phases`,
 * but Jackson is configured `default-property-inclusion: non_null`, so unpopulated object and list
 * fields vanish from the JSON entirely — and the intern branch never rendered.
 */
@Data
@Builder
public class InternDashboard {

    @Builder.Default
    private String type = "INTERN";

    private String internName;
    private String caseNumber;
    private LocalDate internshipStartDate;
    private LocalDate onboardingDate;

    /** §10 #6: named blockers, so the summary says what is actually outstanding. */
    private Readiness readiness;

    private int unreadNotifications;
}
