package com.marta.onboarding.controller;

import com.marta.onboarding.dto.signature.SignRequest;
import com.marta.onboarding.dto.signature.SignatureResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.SignatureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases/{caseId}/signatures")
@RequiredArgsConstructor
@Tag(name = "Signatures", description = "Signature request management")
public class SignatureController {

    private final SignatureService signatureService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List signature requests for a case")
    public ResponseEntity<List<SignatureResponse>> list(@PathVariable UUID caseId) {
        authorizer.require(Action.CASE_VIEW_DETAIL, caseId);
        return ResponseEntity.ok(signatureService.listByCase(caseId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get signature request by ID")
    public ResponseEntity<SignatureResponse> getById(@PathVariable UUID id) {
        UUID caseId = authorizer.caseIdOfSignature(id);
        authorizer.require(Action.CASE_VIEW_DETAIL, caseId);
        return ResponseEntity.ok(signatureService.getById(id));
    }

    @PostMapping("/{id}/sign")
    @Operation(summary = "Sign a document with typed name attestation")
    public ResponseEntity<SignatureResponse> sign(
            @PathVariable UUID id,
            @Valid @RequestBody SignRequest request) {
        UUID caseId = authorizer.caseIdOfSignature(id);
        authorizer.require(Action.SIGNATURE_SIGN_AS_INTERN, caseId);
        return ResponseEntity.ok(signatureService.sign(id, request));
    }
}
