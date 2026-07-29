package com.marta.onboarding.controller;

import com.marta.onboarding.dto.orientation.OrientationResponse;
import com.marta.onboarding.dto.orientation.UpdateOrientationRequest;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.OrientationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orientation")
@RequiredArgsConstructor
@Tag(name = "Orientation", description = "Orientation checklist management")
public class OrientationController {

    private final OrientationService orientationService;
    private final Authorizer authorizer;

    @GetMapping("/intern/{internId}/cohort/{cohortId}")
    @Operation(summary = "Get orientation checklist for intern in cohort")
    public ResponseEntity<OrientationResponse> getByInternAndCohort(
            @PathVariable UUID internId, @PathVariable UUID cohortId) {
        // Self, HR, ADMIN, or assigned POC
        if (!authorizer.currentUserId().equals(internId)
            && !authorizer.isAdmin() && !authorizer.isHr() && !authorizer.isPoc()) {
            throw new com.marta.onboarding.exception.UnauthorizedException("Not permitted");
        }
        return ResponseEntity.ok(orientationService.getByInternAndCohort(internId, cohortId));
    }

    @GetMapping("/cohort/{cohortId}")
    @Operation(summary = "List orientation checklists for a cohort")
    public ResponseEntity<List<OrientationResponse>> listByCohort(@PathVariable UUID cohortId) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        return ResponseEntity.ok(orientationService.listByCohort(cohortId));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update orientation checklist item")
    public ResponseEntity<OrientationResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrientationRequest request) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        return ResponseEntity.ok(orientationService.update(id, request));
    }
}
