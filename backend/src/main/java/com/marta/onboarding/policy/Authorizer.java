package com.marta.onboarding.policy;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.exception.UnauthenticatedException;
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

    /**
     * Evaluate {@link PermissionMatrix} for the current user against a resource.
     *
     * All the role logic lives in the table now. This method's only job is turning a scope into
     * a yes/no by checking ownership or assignment — which is why the two used to get tangled:
     * the old implementation hand-wrote both concerns per action, and drifted from §3.
     */
    public boolean can(Action action, UUID caseId) {
        UserDetailsImpl me = currentUser();
        Scope scope = PermissionMatrix.scopeOf(me.getRole(), action);

        return switch (scope) {
            case NONE     -> false;
            case ALL      -> true;
            case OWN      -> caseId != null && ownsCase(me.getId(), caseId);
            case ASSIGNED -> caseId != null && isAssignedTo(me.getId(), caseId);
        };
    }

    /** Role-level grant, ignoring any specific resource. Drives the UI capability set. */
    public boolean roleCan(Action action) {
        return PermissionMatrix.grants(currentRole(), action);
    }

    // ── task ownership ─────────────────────────────────────────────────────

    /**
     * May the current user change this specific step? This is where §3's "Mark setup step
     * complete" (SERVICE_DESK ✓) and "Mark supervisor prep step complete" (POC A) are
     * actually enforced — the MARK_SETUP and MARK_PREP actions existed but were checked
     * nowhere, and TASK_UPDATE resolved to `HR || isAssignedTo`, which denied Service Desk
     * every write while the UI showed the control as enabled.
     */
    public boolean canUpdateTask(UUID taskId) {
        Task task = taskRepository.findById(taskId)
            .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));

        UUID taskCaseId = task.getCaseEntity().getId();

        // The matrix decides whether this role may touch steps at all, and at what breadth.
        if (!can(Action.TASK_UPDATE, taskCaseId)) {
            return false;
        }

        UserDetailsImpl me = currentUser();
        Role role = me.getRole();
        if (role == Role.ADMIN || role == Role.HR) return true;

        // Beyond that, a role may only clear the steps it owns: §3's "Mark setup step complete"
        // for SERVICE_DESK, "Mark supervisor prep step complete" for POC.
        Action ownerAction = task.getOwnerRole() == Role.POC ? Action.MARK_PREP : Action.MARK_SETUP;
        return role == task.getOwnerRole() && can(ownerAction, taskCaseId);
    }

    public void requireTaskUpdate(UUID taskId) {
        if (!canUpdateTask(taskId)) {
            throw new UnauthorizedException("Not permitted to update this step");
        }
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

    /**
     * Is this user the case's assigned POC?
     *
     * Reads cases.poc_user_id. This previously consulted case_assignments, which no code path
     * ever populated, so it always returned false and every POC permission routed through it
     * denied — CASE_VIEW_PROGRESS, TASK_UPDATE, MARK_PREP, REIMBURSEMENT_APPROVE.
     */
    public boolean isAssignedTo(UUID userId, UUID caseId) {
        return caseRepository.findById(caseId)
            .map(Case::getPocUser)
            .map(poc -> poc.getId().equals(userId))
            .orElse(false);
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
            // 401, not 403 — the caller has no identity, so refreshing may fix it.
            throw new UnauthenticatedException("Not authenticated");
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

    // requireRole(Role...) removed deliberately.
    //
    // It was a second, parallel enforcement style: 21 call sites hard-coded role lists that
    // drifted from §3 — requireRole(ADMIN, HR) on user management let HR mint ADMIN accounts,
    // and requireRole(POC) on a dashboard locked ADMIN out despite §2 making ADMIN a superset.
    // Every route now goes through require(Action, resource), so the matrix is the only place
    // permissions are expressed. Add a row to PermissionMatrix instead of a role list here.
}
