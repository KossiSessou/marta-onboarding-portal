package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ServiceDeskDashboard {

    private int openCases;
    private int inProgressCases;
    private int urgentCases;
    private long totalCases;
}
