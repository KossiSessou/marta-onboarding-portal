package com.marta.onboarding.controller;

import com.marta.onboarding.dto.form.CreateFormRequest;
import com.marta.onboarding.dto.form.FormResponse;
import com.marta.onboarding.dto.form.UpdateFormRequest;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.FormService;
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
@RequestMapping("/api/cases/{caseId}/forms")
@RequiredArgsConstructor
@Tag(name = "Forms", description = "Form management within cases")
public class FormController {

    private final FormService formService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List forms for a case")
    public ResponseEntity<List<FormResponse>> list(@PathVariable UUID caseId) {
        authorizer.require(Action.FORM_VIEW, caseId);
        return ResponseEntity.ok(formService.listByCase(caseId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get form by ID")
    public ResponseEntity<FormResponse> getById(@PathVariable UUID id) {
        UUID caseId = authorizer.caseIdOfForm(id);
        authorizer.require(Action.FORM_VIEW, caseId);
        return ResponseEntity.ok(formService.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a form in a case")
    public ResponseEntity<FormResponse> create(
            @PathVariable UUID caseId,
            @Valid @RequestBody CreateFormRequest request) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        FormResponse response = formService.create(caseId, request);
        return ResponseEntity.created(URI.create("/api/forms/" + response.getId())).body(response);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a form")
    public ResponseEntity<FormResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateFormRequest request) {
        UUID caseId = authorizer.caseIdOfForm(id);
        authorizer.require(Action.FORM_SUBMIT, caseId);
        return ResponseEntity.ok(formService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a form")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        formService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
