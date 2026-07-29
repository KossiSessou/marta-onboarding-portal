package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class HrDashboard {

    private int internsAwaitingApproval;
    private int orientationScheduledToday;
    private int activeCases;
    private int tasksNeedingAttention;
    private List<CaseSummary> recentCases;
    private List<InternSummary> internsNeedingAction;

    @Data
    @Builder
    public static class CaseSummary {
        private String caseNumber;
        private String title;
        private String internName;
        private String status;
        private String priority;
    }

    @Data
    @Builder
    public static class InternSummary {
        private String name;
        private String email;
        private String cohort;
        private int pendingTasks;
        private int pendingDocuments;
    }
}
