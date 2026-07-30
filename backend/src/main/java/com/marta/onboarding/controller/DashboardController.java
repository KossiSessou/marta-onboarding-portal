package com.marta.onboarding.controller;

import com.marta.onboarding.dto.dashboard.*;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Role-based dashboards")
public class DashboardController {

    private final DashboardService dashboardService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "Get dashboard based on current user's role")
    public ResponseEntity<?> getDashboard() {
        if (authorizer.isIntern()) {
            return ResponseEntity.ok(dashboardService.getInternDashboard(authorizer.currentUserId()));
        } else if (authorizer.isHr()) {
            return ResponseEntity.ok(dashboardService.getHrDashboard());
        } else if (authorizer.isPoc()) {
            return ResponseEntity.ok(dashboardService.getPocDashboard(authorizer.currentUserId()));
        } else if (authorizer.currentRole() == com.marta.onboarding.domain.enums.Role.SERVICE_DESK) {
            return ResponseEntity.ok(dashboardService.getServiceDeskDashboard());
        } else if (authorizer.isAdmin()) {
            return ResponseEntity.ok(dashboardService.getAdminDashboard());
        }
        return ResponseEntity.ok(dashboardService.getInternDashboard(authorizer.currentUserId()));
    }

    // The per-role variants (/intern, /hr, /poc, /service-desk, /admin) are gone. They
    // duplicated the dispatch above, the frontend never called them (§9.2 requires it to use
    // GET /api/dashboard), and their role guards were inconsistent with §2's "ADMIN is a
    // superset of HR" — requireRole(POC) meant ADMIN could not open the POC dashboard at all.
}
