package com.marta.onboarding.controller;

import com.marta.onboarding.dto.orientation.OrientationResponse;
import com.marta.onboarding.dto.orientation.UpdateOrientationRequest;
import com.marta.onboarding.policy.Action;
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
        // Self, or a role that records day-of steps.
        //
        // The blanket `|| !authorizer.isPoc()` this replaces let ANY POC read ANY intern's
        // checklist — §3 scopes POC to assigned cases. Assignment cannot be checked here
        // because orientation_checklists is keyed on (intern, cohort) rather than on the case,
        // so there is nothing to join to. Re-keying it is the fix; until then POC is excluded
        // rather than granted everything.
        if (!authorizer.currentUserId().equals(internId)
            && !authorizer.can(Action.RECORD_DAY_OF)) {
            throw new com.marta.onboarding.exception.UnauthorizedException("Not permitted");
        }
        return ResponseEntity.ok(orientationService.getByInternAndCohort(internId, cohortId));
    }

    /**
     * §4's day-of console: every checklist on a case that is still in flight.
     *
     * Replaces the frontend's call to {@code /api/orientation/cohort/current}. That path bound
     * "current" to a {@code @PathVariable UUID}, which cannot convert — so it threw, fell through
     * to the catch-all 500 handler, and the caller's `.catch(() => [])` swallowed it. The console
     * rendered "No orientation sessions scheduled" forever.
     */
    @GetMapping("/active")
    @Operation(summary = "List day-of checklists for cases still in progress")
    public ResponseEntity<List<OrientationResponse>> listActive() {
        authorizer.require(Action.RECORD_DAY_OF);
        return ResponseEntity.ok(orientationService.listActive());
    }

    @GetMapping("/cohort/{cohortId}")
    @Operation(summary = "List orientation checklists for a cohort")
    public ResponseEntity<List<OrientationResponse>> listByCohort(@PathVariable UUID cohortId) {
        authorizer.require(Action.RECORD_DAY_OF);
        return ResponseEntity.ok(orientationService.listByCohort(cohortId));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update orientation checklist item")
    public ResponseEntity<OrientationResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrientationRequest request) {
        authorizer.require(Action.RECORD_DAY_OF);
        return ResponseEntity.ok(orientationService.update(id, request));
    }
}
