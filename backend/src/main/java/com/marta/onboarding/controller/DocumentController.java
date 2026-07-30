package com.marta.onboarding.controller;

import com.marta.onboarding.dto.document.CreateDocumentRequest;
import com.marta.onboarding.dto.document.DocumentResponse;
import com.marta.onboarding.dto.document.ReviewDocumentRequest;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases/{caseId}/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Document upload, download and review")
public class DocumentController {

    private final DocumentService documentService;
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
        authorizer.require(Action.CASE_VIEW_DETAIL, authorizer.caseIdOfDocument(id));
        return ResponseEntity.ok(documentService.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create a document placeholder")
    public ResponseEntity<DocumentResponse> create(
            @PathVariable UUID caseId,
            @Valid @RequestBody CreateDocumentRequest request) {
        authorizer.require(Action.CASE_EDIT, caseId);
        DocumentResponse response = documentService.create(caseId, request);
        return ResponseEntity.created(URI.create("/api/documents/" + response.getId())).body(response);
    }

    @PostMapping("/{id}/upload")
    @Operation(summary = "Upload a file for a document")
    public ResponseEntity<DocumentResponse> upload(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {
        authorizer.require(Action.DOCUMENT_UPLOAD, authorizer.caseIdOfDocument(id));
        // Sniffing, hashing, size and filename handling all live in the service now. The
        // controller previously trusted file.getContentType() — a client-supplied header — and
        // persisted it as fact.
        return ResponseEntity.ok(documentService.upload(id, file));
    }

    /**
     * Serve the stored file.
     *
     * This endpoint did not exist. StorageService.download() was written and never called from
     * anywhere, so an intern could upload a document and HR could never open it — they approved
     * files sight-unseen, and §10 #2's "without a single email attachment" was unreachable.
     *
     * Always an attachment, never inline, and with nosniff: the content type is derived from
     * magic bytes now, but serving user-supplied bytes inline is still not worth the risk.
     */
    @GetMapping("/{id}/download")
    @Operation(summary = "Download the file attached to a document")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) {
        authorizer.require(Action.CASE_VIEW_DETAIL, authorizer.caseIdOfDocument(id));

        var payload = documentService.download(id, authorizer.currentUserId());

        ContentDisposition disposition = ContentDisposition.attachment()
            .filename(payload.filename(), StandardCharsets.UTF_8)
            .build();

        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .header("X-Content-Type-Options", "nosniff")
            .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
            .contentType(payload.contentType() != null
                ? MediaType.parseMediaType(payload.contentType())
                : MediaType.APPLICATION_OCTET_STREAM);

        if (payload.size() != null) {
            response.contentLength(payload.size());
        }
        return response.body(new InputStreamResource(payload.stream()));
    }

    @PostMapping("/{id}/review")
    @Operation(summary = "Approve, reject, or request a correction")
    public ResponseEntity<DocumentResponse> review(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewDocumentRequest request) {
        authorizer.require(Action.DOCUMENT_REVIEW, authorizer.caseIdOfDocument(id));
        // Reviewer identity comes from the authenticated principal, never the request body.
        request.setReviewerUserId(authorizer.currentUserId());
        return ResponseEntity.ok(documentService.review(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a document")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        authorizer.require(Action.DOCUMENT_DELETE, authorizer.caseIdOfDocument(id));
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
