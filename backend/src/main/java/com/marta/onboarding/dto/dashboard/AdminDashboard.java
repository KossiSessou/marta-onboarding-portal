package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

/**
 * §4 Admin: "Everything HR has, plus user management, template editors, notification delivery log."
 *
 * The delivery counters are the useful half of that log — they only became possible once
 * notifications gained a status column (V11).
 */
@Data
@Builder
public class AdminDashboard {

    @Builder.Default
    private String type = "ADMIN";

    private int totalUsers;
    private int totalInterns;
    private int invitedUsers;
    private int activeCases;

    private int notificationsPending;
    private int notificationsFailed;
}
