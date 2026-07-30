package com.marta.onboarding.controller;

import com.marta.onboarding.dto.reimbursement.CreateReimbursementRequest;
import com.marta.onboarding.dto.reimbursement.ReimbursementResponse;
import com.marta.onboarding.dto.reimbursement.ReviewReimbursementRequest;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.ReimbursementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Reimbursements", description = "Reimbursement management")
public class ReimbursementController {

    private final ReimbursementService reimbursementService;
    private final Authorizer authorizer;

    @GetMapping("/cases/{caseId}/reimbursements")
    @Operation(summary = "List reimbursements for a case")
    public ResponseEntity<List<ReimbursementResponse>> listByCase(@PathVariable UUID caseId) {
        authorizer.require(Action.CASE_VIEW_DETAIL, caseId);
        return ResponseEntity.ok(reimbursementService.listByCase(caseId));
    }

    @GetMapping("/interns/{internId}/reimbursements")
    @Operation(summary = "List reimbursements for an intern")
    public ResponseEntity<List<ReimbursementResponse>> listByIntern(@PathVariable UUID internId) {
        // Self, or a role that reviews reimbursements.
        //
        // `!isPoc()` let any POC read any intern's expense claims. Assignment is per-case and
        // this route is per-intern, so there is nothing to scope against here — narrow to the
        // approver grant rather than waving every POC through.
        if (!authorizer.currentUserId().equals(internId)
            && !authorizer.can(Action.REIMBURSEMENT_APPROVE)) {
            throw new com.marta.onboarding.exception.UnauthorizedException("Not permitted");
        }
        return ResponseEntity.ok(reimbursementService.listByIntern(internId));
    }

    @GetMapping("/reimbursements/pending")
    @Operation(summary = "List pending reimbursements")
    public ResponseEntity<List<ReimbursementResponse>> listPending() {
        // Collection endpoint, so no resource to scope against: this is the role-level grant.
        authorizer.require(Action.REIMBURSEMENT_APPROVE);
        return ResponseEntity.ok(reimbursementService.listPending());
    }

    @PostMapping("/cases/{caseId}/reimbursements")
    @Operation(summary = "Submit a reimbursement request")
    public ResponseEntity<ReimbursementResponse> create(
            @PathVariable UUID caseId,
            @Valid @RequestBody CreateReimbursementRequest request) {
        authorizer.require(Action.REIMBURSEMENT_SUBMIT, caseId);
        ReimbursementResponse response = reimbursementService.create(
            caseId, authorizer.currentUserId(), request);
        return ResponseEntity.created(URI.create("/api/reimbursements/" + response.getId())).body(response);
    }

    @PatchMapping("/reimbursements/{id}/review")
    @Operation(summary = "Review a reimbursement request")
    public ResponseEntity<ReimbursementResponse> review(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewReimbursementRequest request) {
        UUID caseId = authorizer.caseIdOfReimbursement(id);
        authorizer.require(Action.REIMBURSEMENT_APPROVE, caseId);
        return ResponseEntity.ok(reimbursementService.review(id, request, authorizer.currentUser().getEmail()));
    }
}
