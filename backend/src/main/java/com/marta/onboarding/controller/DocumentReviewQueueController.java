package com.marta.onboarding.controller;

import com.marta.onboarding.dto.document.DocumentResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * §4 HR: "document review queue". Cross-case, so it cannot live under /cases/{caseId}.
 *
 * Gated on DOCUMENT_REVIEW, which is HR and ADMIN — the queue exposes intern names alongside
 * document labels, which §3.1 places in the detail bucket.
 */
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Tag(name = "Document review queue", description = "Documents awaiting an HR decision")
public class DocumentReviewQueueController {

    private final DocumentService documentService;
    private final Authorizer authorizer;

    @GetMapping("/awaiting-review")
    @Operation(summary = "List documents awaiting review, oldest first")
    public ResponseEntity<List<DocumentResponse>> awaitingReview() {
        authorizer.require(Action.DOCUMENT_REVIEW);
        return ResponseEntity.ok(documentService.listAwaitingReview());
    }
}
