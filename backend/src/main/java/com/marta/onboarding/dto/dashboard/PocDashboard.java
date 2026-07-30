package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * §4 POC: "Card per assigned intern: name, start date, progress bar, blockers, onboarding date."
 *
 * Assigned cases are read from cases.poc_user_id. Until that column was populated, this was empty
 * for every POC — the old query joined case_assignments, which nothing ever wrote to.
 */
@Data
@Builder
public class PocDashboard {

    @Builder.Default
    private String type = "POC";

    private int assignedInterns;
    private int internsWithBlockers;

    private List<InternProgress> interns;

    @Data
    @Builder
    public static class InternProgress {
        private UUID caseId;
        private String name;
        private LocalDate internshipStartDate;
        private LocalDate onboardingDate;
        private int percentComplete;
        private int outstandingBlockers;
        private boolean ready;
    }
}
