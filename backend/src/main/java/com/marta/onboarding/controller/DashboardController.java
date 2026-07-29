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

    @GetMapping("/intern")
    @Operation(summary = "Get intern dashboard")
    public ResponseEntity<InternDashboard> getInternDashboard() {
        return ResponseEntity.ok(dashboardService.getInternDashboard(authorizer.currentUserId()));
    }

    @GetMapping("/hr")
    @Operation(summary = "Get HR dashboard")
    public ResponseEntity<HrDashboard> getHrDashboard() {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR,
                              com.marta.onboarding.domain.enums.Role.ADMIN);
        return ResponseEntity.ok(dashboardService.getHrDashboard());
    }

    @GetMapping("/poc")
    @Operation(summary = "Get POC dashboard")
    public ResponseEntity<PocDashboard> getPocDashboard() {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.POC);
        return ResponseEntity.ok(dashboardService.getPocDashboard(authorizer.currentUserId()));
    }

    @GetMapping("/service-desk")
    @Operation(summary = "Get Service Desk dashboard")
    public ResponseEntity<ServiceDeskDashboard> getServiceDeskDashboard() {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.SERVICE_DESK);
        return ResponseEntity.ok(dashboardService.getServiceDeskDashboard());
    }

    @GetMapping("/admin")
    @Operation(summary = "Get Admin dashboard")
    public ResponseEntity<AdminDashboard> getAdminDashboard() {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.ADMIN);
        return ResponseEntity.ok(dashboardService.getAdminDashboard());
    }
}
