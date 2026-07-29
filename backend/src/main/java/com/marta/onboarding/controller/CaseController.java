package com.marta.onboarding.controller;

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
            @RequestParam(defaultValue = "20") int size) {

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<CaseResponse> result;

        if (authorizer.isAdmin() || authorizer.isHr()) {
            result = caseService.listOpen(pageRequest);
        } else if (authorizer.currentRole() == com.marta.onboarding.domain.enums.Role.SERVICE_DESK) {
            // §3.1: Service Desk sees all cases (progress view is wide)
            result = caseService.listOpen(pageRequest);
        } else if (authorizer.isPoc()) {
            result = caseService.listByAssignee(authorizer.currentUserId(), pageRequest);
        } else {
            result = caseService.listByIntern(authorizer.currentUserId(), pageRequest);
        }

        return ResponseEntity.ok(toPageResponse(result));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get case by ID")
    public ResponseEntity<CaseResponse> getById(@PathVariable UUID id) {
        authorizer.require(Action.CASE_VIEW_DETAIL, id);
        return ResponseEntity.ok(caseService.getById(id));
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

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a case")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.ADMIN);
        caseService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/templates")
    @Operation(summary = "List case templates")
    public ResponseEntity<PageResponse<CaseResponse>> listTemplates(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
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
