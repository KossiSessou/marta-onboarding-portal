package com.marta.onboarding.controller;

import com.marta.onboarding.domain.AuditLog;
import com.marta.onboarding.dto.audit.AuditLogResponse;
import com.marta.onboarding.dto.common.PageResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.repository.AuditLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * §3: "View audit log" is HR and ADMIN. Read-only by construction — there is no write endpoint
 * and the table rejects UPDATE/DELETE at the database.
 *
 * Action.AUDIT_VIEW existed in the policy enum from the start but was checked nowhere, because
 * there was no audit log and no endpoint to guard.
 */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Tag(name = "Audit", description = "Append-only audit trail (BR-11)")
public class AuditController {

    private final AuditLogRepository auditLogRepository;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List audit entries, optionally scoped to one case")
    public ResponseEntity<PageResponse<AuditLogResponse>> list(
            @RequestParam(required = false) UUID caseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        authorizer.require(Action.AUDIT_VIEW);

        PageRequest pageRequest = PageRequest.of(page, Math.min(size, 200));
        Page<AuditLog> result = caseId == null
            ? auditLogRepository.findAllByOrderByOccurredAtDesc(pageRequest)
            : auditLogRepository.findByCaseIdOrderByOccurredAtDesc(caseId, pageRequest);

        return ResponseEntity.ok(PageResponse.<AuditLogResponse>builder()
            .content(result.getContent().stream().map(this::toResponse).toList())
            .page(result.getNumber())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .first(result.isFirst())
            .last(result.isLast())
            .build());
    }

    private AuditLogResponse toResponse(AuditLog a) {
        return AuditLogResponse.builder()
            .id(a.getId())
            .occurredAt(a.getOccurredAt())
            .actorEmail(a.getActorEmail())
            .actorRole(a.getActorRole())
            .action(a.getAction())
            .entityType(a.getEntityType())
            .entityId(a.getEntityId())
            .caseId(a.getCaseId())
            .summary(a.getSummary())
            .details(a.getDetails())
            .build();
    }
}
