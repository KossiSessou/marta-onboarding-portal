package com.marta.onboarding.controller;

import com.marta.onboarding.dto.cases.CaseProgressResponse;
import com.marta.onboarding.dto.cases.CaseResponse;
import com.marta.onboarding.dto.cases.CreateCaseRequest;
import com.marta.onboarding.dto.cases.UpdateCaseRequest;
import com.marta.onboarding.dto.common.PageResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.CaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases")
@RequiredArgsConstructor
@Tag(name = "Cases", description = "Case management")
public class CaseController {

    private final CaseService caseService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List cases (filtered by role)")
    public ResponseEntity<PageResponse<CaseResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            /**
             * ACTIVE (default), ALL, or a specific CaseStatus. Without this HR could only ever see
             * open cases, so a case vanished from the UI the moment it completed.
             */
            @RequestParam(required = false) String status) {

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<CaseResponse> result;

        if (authorizer.isAdmin() || authorizer.isHr()
                || authorizer.currentRole() == com.marta.onboarding.domain.enums.Role.SERVICE_DESK) {
            // §3.1: Service Desk sees all cases too — the progress view is deliberately wide.
            result = listForManagement(status, pageRequest);
        } else if (authorizer.isPoc()) {
            result = caseService.listByAssignee(authorizer.currentUserId(), pageRequest);
        } else {
            result = caseService.listByIntern(authorizer.currentUserId(), pageRequest);
        }

        return ResponseEntity.ok(toPageResponse(result));
    }

    private Page<CaseResponse> listForManagement(String status, PageRequest pageRequest) {
        if (status == null || status.isBlank() || "ACTIVE".equalsIgnoreCase(status)) {
            return caseService.listOpen(pageRequest);
        }
        if ("ALL".equalsIgnoreCase(status)) {
            return caseService.listAll(pageRequest);
        }
        try {
            return caseService.listByStatus(
                com.marta.onboarding.domain.enums.CaseStatus.valueOf(status.toUpperCase()), pageRequest);
        } catch (IllegalArgumentException e) {
            throw new com.marta.onboarding.exception.BusinessRuleException("Unknown case status: " + status);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full case detail (includes documents and PII)")
    public ResponseEntity<CaseResponse> getById(@PathVariable UUID id) {
        authorizer.require(Action.CASE_VIEW_DETAIL, id);
        return ResponseEntity.ok(caseService.getById(id));
    }

    /**
     * §10 #5: "Any role can open a case and see, in one screen, exactly which step the intern is
     * on and who is holding it up."
     *
     * The wide grant — Service Desk sees every case, POC their assigned ones — with no document
     * contents, form contents, or PII (§3.1). Previously there was no such endpoint, so Service
     * Desk could list every case via GET /api/cases and then 403 on each one.
     */
    @GetMapping("/{id}/progress")
    @Operation(summary = "Get PII-free progress view of a case")
    public ResponseEntity<CaseProgressResponse> getProgress(@PathVariable UUID id) {
        authorizer.require(Action.CASE_VIEW_PROGRESS, id);
        return ResponseEntity.ok(caseService.getProgress(id));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Mark onboarding complete (BR-07, BR-08, BR-09)")
    public ResponseEntity<CaseResponse> complete(@PathVariable UUID id) {
        authorizer.require(Action.CASE_COMPLETE, id);
        return ResponseEntity.ok(caseService.complete(id));
    }

    @PostMapping
    @Operation(summary = "Create a new case")
    public ResponseEntity<CaseResponse> create(@Valid @RequestBody CreateCaseRequest request) {
        authorizer.require(Action.CASE_CREATE);
        CaseResponse response = caseService.create(request);
        return ResponseEntity.created(URI.create("/api/cases/" + response.getId())).body(response);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a case")
    public ResponseEntity<CaseResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateCaseRequest request) {
        authorizer.require(Action.CASE_EDIT, id);
        return ResponseEntity.ok(caseService.update(id, request));
    }

    // No delete endpoint. Cases cascade to tasks, documents, forms, signatures and
    // reimbursements, so one call erased an intern's entire record with no audit row. BR-10
    // models ending a case as a WITHDRAWN status transition, which PATCH already expresses and
    // which leaves the history intact.

    @GetMapping("/templates")
    @Operation(summary = "List case templates")
    public ResponseEntity<PageResponse<CaseResponse>> listTemplates(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        // §3 groups templates with user management, and §8 defers the editors entirely.
        authorizer.require(Action.USER_MANAGE);
        PageRequest pageRequest = PageRequest.of(page, size);
        return ResponseEntity.ok(toPageResponse(caseService.listTemplates(pageRequest)));
    }

    private PageResponse<CaseResponse> toPageResponse(Page<CaseResponse> page) {
        return PageResponse.<CaseResponse>builder()
            .content(page.getContent())
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .first(page.isFirst())
            .last(page.isLast())
            .build();
    }
}
