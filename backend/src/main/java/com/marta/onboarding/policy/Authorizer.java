package com.marta.onboarding.policy;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.exception.UnauthorizedException;
import com.marta.onboarding.repository.*;
import com.marta.onboarding.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Single authorization entry point. Resource-aware: checks role AND ownership/assignment.
 *
 * §3.1 split: CASE_VIEW_PROGRESS (wide — phase, steps, blockers, dates) vs
 *              CASE_VIEW_DETAIL   (narrow — documents, forms, PII).
 *
 * Usage in services:
 *   authorizer.require(CASE_VIEW_PROGRESS, caseId);
 *   authorizer.require(CASE_VIEW_DETAIL, caseId);
 *
 * 404 (not 403) when a user may not see a record — prevents leaking existence.
 */
@Component
@RequiredArgsConstructor
public class Authorizer {

    private final CaseRepository caseRepository;
    private final CaseAssignmentRepository assignmentRepository;
    private final TaskRepository taskRepository;
    private final DocumentRepository documentRepository;
    private final FormRepository formRepository;
    private final SignatureRequestRepository signatureRequestRepository;
    private final ReimbursementRepository reimbursementRepository;
    private final NotificationRepository notificationRepository;
    private final OrientationChecklistRepository orientationChecklistRepository;

    /** Throws UnauthorizedException if the current user may not perform action. */
    public void require(Action action) {
        if (!can(action)) {
            throw new UnauthorizedException("Not permitted: " + action);
        }
    }

    /** Throws UnauthorizedException if the current user may not perform action on resource. */
    public void require(Action action, UUID caseId) {
        if (!can(action, caseId)) {
            throw new UnauthorizedException("Not permitted: " + action);
        }
    }

    /** Throws 404-style ResourceNotFoundException when the user may not see this case. */
    public void requireViewOrHide(UUID caseId) {
        if (!can(Action.CASE_VIEW_DETAIL, caseId)) {
            throw new ResourceNotFoundException("Case", "id", caseId);
        }
    }

    /** Throws 404 when the user may not see a child resource's parent case. */
    public UUID requireChildOrHide(UUID childCaseId, UUID pathCaseId) {
        if (!can(Action.CASE_VIEW_DETAIL, childCaseId)) {
            throw new ResourceNotFoundException("Resource", "id", pathCaseId);
        }
        if (!childCaseId.equals(pathCaseId)) {
            throw new ResourceNotFoundException("Resource", "id", pathCaseId);
        }
        return childCaseId;
    }

    // ── capability predicates ──────────────────────────────────────────────

    public boolean can(Action action) {
        return can(action, (UUID) null);
    }

    public boolean can(Action action, UUID caseId) {
        UserDetailsImpl me = currentUser();
        Role role = me.getRole();

        if (role == Role.ADMIN) return true;

        return switch (action) {
            case CASE_CREATE, CASE_COMPLETE,
                 DOCUMENT_REVIEW, DOCUMENT_DELETE,
                 ORIENTATION_SCHEDULE, ORIENTATION_RECORD,
                 SIGNATURE_CAPTURE_HR,
                 PUBLISH_DATE, RECORD_BADGE, RECORD_DAY_OF  -> role == Role.HR;

            case CASE_VIEW_PROGRESS -> switch (role) {
                case HR, SERVICE_DESK -> true; // §3.1: wide — SD sees all for queue
                case INTERN     -> caseId != null && ownsCase(me.getId(), caseId);
                case POC        -> caseId != null && isAssignedTo(me.getId(), caseId);
                default         -> false;
            };

            case CASE_VIEW_DETAIL, TASK_VIEW, FORM_VIEW -> switch (role) {
                case HR         -> true;
                case INTERN     -> caseId != null && ownsCase(me.getId(), caseId);
                case POC        -> caseId != null && isAssignedTo(me.getId(), caseId);
                // §3.1: Service Desk gets progress but NOT detail (no PII)
                default         -> false;
            };

            case CASE_EDIT -> role == Role.HR;

            case TASK_CREATE, TASK_DELETE -> role == Role.HR;

            case TASK_UPDATE -> role == Role.HR
                || (caseId != null && isAssignedTo(me.getId(), caseId));

            case DOCUMENT_UPLOAD, FORM_SUBMIT,
                 SIGNATURE_SIGN_AS_INTERN,
                 WATCH_VIDEO, SELECT_DATE     -> role == Role.INTERN
                && caseId != null && ownsCase(me.getId(), caseId);

            case REIMBURSEMENT_SUBMIT -> role == Role.INTERN
                && caseId != null && ownsCase(me.getId(), caseId);

            case REIMBURSEMENT_APPROVE -> role == Role.HR
                || (role == Role.POC && caseId != null && isAssignedTo(me.getId(), caseId));

            case MARK_SETUP -> role == Role.HR || role == Role.SERVICE_DESK;

            case MARK_PREP -> role == Role.HR
                || (role == Role.POC && caseId != null && isAssignedTo(me.getId(), caseId));

            case USER_MANAGE, AUDIT_VIEW -> false; // ADMIN already returned true above
            default -> false;
        };
    }

    // ── child-resource case resolution ─────────────────────────────────────

    public UUID caseIdOfTask(UUID taskId) {
        return taskRepository.findById(taskId)
            .map(t -> t.getCaseEntity().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
    }

    public UUID caseIdOfDocument(UUID documentId) {
        return documentRepository.findById(documentId)
            .map(d -> d.getCaseEntity().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Document", "id", documentId));
    }

    public UUID caseIdOfForm(UUID formId) {
        return formRepository.findById(formId)
            .map(f -> f.getCaseEntity().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Form", "id", formId));
    }

    public UUID caseIdOfSignature(UUID signatureId) {
        return signatureRequestRepository.findById(signatureId)
            .map(s -> s.getCaseEntity().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Signature", "id", signatureId));
    }

    public UUID caseIdOfReimbursement(UUID reimbursementId) {
        return reimbursementRepository.findById(reimbursementId)
            .map(r -> r.getCaseEntity().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Reimbursement", "id", reimbursementId));
    }

    // ── ownership / assignment helpers ─────────────────────────────────────

    public boolean ownsCase(UUID userId, UUID caseId) {
        return caseRepository.findById(caseId)
            .map(c -> c.getIntern().getId().equals(userId))
            .orElse(false);
    }

    public boolean isAssignedTo(UUID userId, UUID caseId) {
        return assignmentRepository.findByCaseIdAndActiveTrue(caseId).stream()
            .anyMatch(a -> a.getUser().getId().equals(userId));
    }

    public boolean ownsNotification(UUID userId, UUID notificationId) {
        return notificationRepository.findById(notificationId)
            .map(n -> n.getRecipientId().equals(userId))
            .orElse(false);
    }

    public boolean ownsOrientation(UUID userId, UUID orientationId) {
        return orientationChecklistRepository.findById(orientationId)
            .map(o -> o.getIntern().getId().equals(userId))
            .orElse(false);
    }

    // ── current user ───────────────────────────────────────────────────────

    public UserDetailsImpl currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new UnauthorizedException("Not authenticated");
        }
        return (UserDetailsImpl) auth.getPrincipal();
    }

    public UUID currentUserId() {
        return currentUser().getId();
    }

    public Role currentRole() {
        return currentUser().getRole();
    }

    public boolean isIntern() {
        return currentRole() == Role.INTERN;
    }

    public boolean isHr() {
        return currentRole() == Role.HR;
    }

    public boolean isAdmin() {
        return currentRole() == Role.ADMIN;
    }

    public boolean isPoc() {
        return currentRole() == Role.POC;
    }

    /** Role-only check (no resource). Use sparingly — prefer require(Action, caseId). */
    public void requireRole(Role... roles) {
        Role current = currentRole();
        for (Role role : roles) {
            if (current == role) return;
        }
        throw new UnauthorizedException("Insufficient permissions. Required: " + java.util.Arrays.toString(roles));
    }
}
