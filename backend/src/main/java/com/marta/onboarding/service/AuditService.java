package com.marta.onboarding.service;

import com.marta.onboarding.domain.AuditLog;
import com.marta.onboarding.repository.AuditLogRepository;
import com.marta.onboarding.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Writes audit rows (BR-11: "exactly one audit row" per state-changing action).
 *
 * Calls join the caller's transaction on purpose: if the business change rolls back, its audit
 * row must roll back with it. An audit row describing something that did not happen is worse
 * than no row.
 *
 * The actor is read from the security context rather than passed in, so callers cannot
 * accidentally attribute an action to the wrong user. A null actor means a scheduled job.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void record(String action, String entityType, UUID entityId, UUID caseId, String summary) {
        record(action, entityType, entityId, caseId, summary, null);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void record(String action, String entityType, UUID entityId, UUID caseId,
                       String summary, Map<String, Object> details) {

        AuditLog.AuditLogBuilder entry = AuditLog.builder()
            .action(action)
            .entityType(entityType)
            .entityId(entityId)
            .caseId(caseId)
            .summary(truncate(summary))
            .details(details);

        currentActor().ifPresent(actor -> entry
            .actorUserId(actor.getId())
            .actorEmail(actor.getUsername())
            .actorRole(actor.getRole().name()));

        auditLogRepository.save(entry.build());
    }

    /** Convenience for the common before/after shape. */
    public static Map<String, Object> change(String field, Object before, Object after) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("field", field);
        details.put("before", before == null ? null : before.toString());
        details.put("after", after == null ? null : after.toString());
        return details;
    }

    private java.util.Optional<UserDetailsImpl> currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl principal)) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(principal);
    }

    /** summary is VARCHAR(500); truncate rather than fail the business transaction. */
    private String truncate(String summary) {
        if (summary == null) return "";
        return summary.length() <= 500 ? summary : summary.substring(0, 497) + "...";
    }
}
