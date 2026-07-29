package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PocDashboard {

    private String cohortName;
    private List<InternProgress> interns;
    private int activeCases;
    private int pendingTasks;

    @Data
    @Builder
    public static class InternProgress {
        private String name;
        private String email;
        private int phasePercent;
        private String currentPhase;
        private int pendingTasks;
        private int pendingDocuments;
    }
}
