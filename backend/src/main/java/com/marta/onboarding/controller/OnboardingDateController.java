package com.marta.onboarding.controller;

import com.marta.onboarding.dto.onboardingdate.*;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.OnboardingDateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/onboarding-dates")
@RequiredArgsConstructor
@Tag(name = "Onboarding Dates", description = "Onboarding date option management and intern selection")
public class OnboardingDateController {

    private final OnboardingDateService dateService;
    private final Authorizer authorizer;

    @GetMapping("/options")
    @Operation(summary = "List onboarding date options")
    public ResponseEntity<List<OnboardingDateOptionResponse>> listOptions() {
        if (authorizer.isIntern()) {
            return ResponseEntity.ok(dateService.listPublishedOptions());
        }
        authorizer.require(Action.PUBLISH_DATE);
        return ResponseEntity.ok(dateService.listAllOptions());
    }

    @PostMapping("/options")
    @Operation(summary = "Create a new onboarding date option (HR/Admin)")
    public ResponseEntity<OnboardingDateOptionResponse> createOption(
            @Valid @RequestBody CreateDateOptionRequest request) {
        authorizer.require(Action.PUBLISH_DATE);
        return ResponseEntity.ok(dateService.createOption(request));
    }

    @PatchMapping("/options/{optionId}/publish")
    @Operation(summary = "Publish or unpublish an onboarding date option")
    public ResponseEntity<OnboardingDateOptionResponse> togglePublish(
            @PathVariable UUID optionId,
            @RequestParam boolean published) {
        authorizer.require(Action.PUBLISH_DATE);
        return ResponseEntity.ok(dateService.togglePublish(optionId, published));
    }

    @PostMapping("/cases/{caseId}/select")
    @Operation(summary = "Select an onboarding date (Intern)")
    public ResponseEntity<OnboardingDateSelectionResponse> selectDate(
            @PathVariable UUID caseId,
            @Valid @RequestBody SelectDateRequest request) {
        authorizer.require(Action.SELECT_DATE, caseId);
        return ResponseEntity.ok(dateService.selectDate(caseId, request.getOptionId(), authorizer.currentUserId()));
    }

    @GetMapping("/cases/{caseId}/selection")
    @Operation(summary = "Get current date selection for a case")
    public ResponseEntity<OnboardingDateSelectionResponse> getSelection(@PathVariable UUID caseId) {
        authorizer.require(Action.CASE_VIEW_PROGRESS, caseId);
        return ResponseEntity.ok(dateService.getMySelection(caseId));
    }
}
