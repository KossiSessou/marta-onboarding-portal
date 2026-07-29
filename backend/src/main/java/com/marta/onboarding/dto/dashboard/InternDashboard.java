package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class InternDashboard {

    private String welcomeMessage;
    private PhaseProgress[] phases;
    private List<TaskSummary> upcomingTasks;
    private DocumentSummary documents;
    private int unreadNotifications;
    private List<RecentActivity> recentActivity;

    @Data
    @Builder
    public static class PhaseProgress {
        private int phase;
        private String label;
        private String color;
        private int percentComplete;
        private String status;
    }

    @Data
    @Builder
    public static class TaskSummary {
        private String title;
        private String dueDate;
        private String status;
    }

    @Data
    @Builder
    public static class DocumentSummary {
        private int total;
        private int received;
        private boolean allReceived;
    }

    @Data
    @Builder
    public static class RecentActivity {
        private String type;
        private String title;
        private String timestamp;
    }
}
