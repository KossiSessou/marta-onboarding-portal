package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

/**
 * §4 Service Desk: one flat queue. This is the summary above it.
 *
 * Counts the steps this role owns, not cases. The previous version counted cases by status —
 * `urgentCases` was never computed at all and always returned 0, which happened to be the field
 * the frontend keyed on.
 */
@Data
@Builder
public class ServiceDeskDashboard {

    @Builder.Default
    private String type = "SERVICE_DESK";

    private int openSteps;
    private int overdueSteps;
    private int dueThisWeek;
}
