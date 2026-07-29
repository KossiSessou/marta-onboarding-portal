package com.marta.onboarding.controller;

import com.marta.onboarding.dto.orientation.OrientationResponse;
import com.marta.onboarding.repository.CohortRepository;
import com.marta.onboarding.service.OrientationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cohorts")
@RequiredArgsConstructor
@Tag(name = "Cohorts", description = "Cohort operations")
public class CohortController {

    private final CohortRepository cohortRepository;
    private final OrientationService orientationService;

    @GetMapping("/current")
    @Operation(summary = "Get the current active cohort's orientation checklist")
    public ResponseEntity<List<OrientationResponse>> getCurrentCohortOrientation() {
        var active = cohortRepository.findActiveCohorts();
        if (active.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        UUID currentCohortId = active.get(0).getId();
        return ResponseEntity.ok(orientationService.listByCohort(currentCohortId));
    }
}
