package com.marta.onboarding.controller;

import com.marta.onboarding.dto.document.CreateDocumentRequest;
import com.marta.onboarding.dto.document.DocumentResponse;
import com.marta.onboarding.dto.document.UpdateDocumentRequest;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.DocumentService;
import com.marta.onboarding.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases/{caseId}/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Document management within cases")
public class DocumentController {

    private final DocumentService documentService;
    private final StorageService storageService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List documents for a case")
    public ResponseEntity<List<DocumentResponse>> list(@PathVariable UUID caseId) {
        authorizer.require(Action.CASE_VIEW_DETAIL, caseId);
        return ResponseEntity.ok(documentService.listByCase(caseId));
    }

    @GetMapping("/required")
    @Operation(summary = "List required documents for a case")
    public ResponseEntity<List<DocumentResponse>> listRequired(@PathVariable UUID caseId) {
        authorizer.require(Action.CASE_VIEW_DETAIL, caseId);
        return ResponseEntity.ok(documentService.listRequiredByCase(caseId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get document by ID")
    public ResponseEntity<DocumentResponse> getById(@PathVariable UUID id) {
        UUID actualCaseId = authorizer.caseIdOfDocument(id);
        authorizer.require(Action.CASE_VIEW_DETAIL, actualCaseId);
        return ResponseEntity.ok(documentService.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a document placeholder")
    public ResponseEntity<DocumentResponse> create(
            @PathVariable UUID caseId,
            @Valid @RequestBody CreateDocumentRequest request) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        DocumentResponse response = documentService.create(caseId, request);
        return ResponseEntity.created(URI.create("/api/documents/" + response.getId())).body(response);
    }

    @PostMapping("/{id}/upload")
    @Operation(summary = "Upload file for a document")
    public ResponseEntity<DocumentResponse> upload(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) throws IOException {
        UUID caseId = authorizer.caseIdOfDocument(id);
        authorizer.require(Action.DOCUMENT_UPLOAD, caseId);
        String key = storageService.generateKey("documents", file.getOriginalFilename());
        storageService.upload(key, file.getInputStream(), file.getContentType());
        DocumentResponse response = documentService.upload(id, key, file.getContentType(), file.getSize());
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update document status")
    public ResponseEntity<DocumentResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDocumentRequest request) {
        UUID caseId = authorizer.caseIdOfDocument(id);
        authorizer.require(Action.DOCUMENT_REVIEW, caseId);
        return ResponseEntity.ok(documentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a document")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.HR, com.marta.onboarding.domain.enums.Role.ADMIN);
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
