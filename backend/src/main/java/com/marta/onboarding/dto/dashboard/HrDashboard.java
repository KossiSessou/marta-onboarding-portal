package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * §4 HR: "Counters (active cases, documents awaiting review, overdue items, ready for orientation)"
 * plus a recent-cases list.
 *
 * Every counter below was declared on this DTO and never populated, so the JSON carried only
 * `activeCases` and the frontend's `"recentCases" in dashboard` check was always false.
 */
@Data
@Builder
public class HrDashboard {

    @Builder.Default
    private String type = "HR";

    private int activeCases;
    private int documentsAwaitingReview;
    private int overdueItems;
    private int readyForOrientation;

    private List<CaseSummary> recentCases;

    @Data
    @Builder
    public static class CaseSummary {
        private UUID id;
        private String caseNumber;
        private String internName;
        private String department;
        private LocalDate internshipStartDate;
        private String status;
        private int outstandingBlockers;
        private boolean ready;
    }
}
