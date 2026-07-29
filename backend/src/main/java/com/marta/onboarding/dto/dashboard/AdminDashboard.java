package com.marta.onboarding.dto.dashboard;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminDashboard {

    private int totalUsers;
    private int totalInterns;
    private int totalCases;
    private int totalTemplates;
}
