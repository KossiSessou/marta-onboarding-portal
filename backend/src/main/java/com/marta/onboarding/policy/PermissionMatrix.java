package com.marta.onboarding.policy;

import com.marta.onboarding.domain.enums.Role;

import java.util.EnumMap;
import java.util.Map;

import static com.marta.onboarding.policy.Action.*;
import static com.marta.onboarding.policy.Scope.*;

/**
 * specs.md §3, transcribed. The single source of truth for who may do what.
 *
 * This exists because the matrix used to be implemented three times over — {@code
 * Authorizer.can()}, {@code AuthService.buildCapabilities()}, and the frontend's route-group
 * and sidebar role literals — and the copies disagreed in seven places. Every disagreement was
 * a user-visible bug: a control that rendered and then 403'd, or one hidden from someone
 * entitled to it. {@code buildCapabilities} is now derived from this table rather than
 * hand-maintained, so it cannot drift again.
 *
 * Read the rows against §3. Where §3 is silent, the choice is noted inline.
 */
public final class PermissionMatrix {

    private static final Map<Action, Map<Role, Scope>> TABLE = new EnumMap<>(Action.class);

    static {
        //   Action                     INTERN     HR     SERVICE_DESK   POC        ADMIN
        row(CASE_VIEW_PROGRESS,         OWN,       ALL,   ALL,           ASSIGNED,  ALL);
        // §3.1: detail means documents, forms, DOB, address, personal email. Deliberately
        // narrower than progress — Service Desk needs the queue, not the PII, and POC is
        // light-touch supervision. Collapsing these two is "the mistake that produces either a
        // useless queue or a PII leak".
        row(CASE_VIEW_DETAIL,           OWN,       ALL,   NONE,          NONE,      ALL);
        row(CASE_CREATE,                NONE,      ALL,   NONE,          NONE,      ALL);
        row(CASE_EDIT,                  NONE,      ALL,   NONE,          NONE,      ALL);
        row(CASE_COMPLETE,              NONE,      ALL,   NONE,          NONE,      ALL);

        row(DOCUMENT_UPLOAD,            OWN,       ALL,   NONE,          NONE,      ALL);
        row(DOCUMENT_REVIEW,            NONE,      ALL,   NONE,          NONE,      ALL);
        // Not a §3 row of its own; grouped with review, which is the HR/ADMIN document remit.
        row(DOCUMENT_DELETE,            NONE,      ALL,   NONE,          NONE,      ALL);

        // §3 gives HR "—" on submitting forms and recording video completion: those are the
        // intern's own attestations, and HR performing them on their behalf would be a
        // falsified record. ADMIN retains them for support purposes.
        row(FORM_SUBMIT,                OWN,       NONE,  NONE,          NONE,      ALL);
        // Viewing form contents is part of §3.1's detail bucket, so it tracks CASE_VIEW_DETAIL.
        row(FORM_VIEW,                  OWN,       ALL,   NONE,          NONE,      ALL);
        row(WATCH_VIDEO,                OWN,       NONE,  NONE,          NONE,      ALL);

        row(PUBLISH_DATE,               NONE,      ALL,   NONE,          NONE,      ALL);
        // §3 gives HR "✓" here and §5.2 says "HR can override or reassign a selection
        // (audited)". The old Authorizer required role == INTERN, so HR could not override at
        // all, while buildCapabilities advertised that they could.
        row(SELECT_DATE,                OWN,       ALL,   NONE,          NONE,      ALL);

        // Coarse gate on task mutation. Which specific step a user may change also depends on
        // that step's owner_role — see Authorizer.canUpdateTask.
        row(TASK_VIEW,                  OWN,       ALL,   ALL,           ASSIGNED,  ALL);
        row(TASK_UPDATE,                NONE,      ALL,   ALL,           ASSIGNED,  ALL);
        row(TASK_CREATE,                NONE,      ALL,   NONE,          NONE,      ALL);
        row(TASK_DELETE,                NONE,      ALL,   NONE,          NONE,      ALL);

        row(MARK_SETUP,                 NONE,      ALL,   ALL,           NONE,      ALL);
        row(MARK_PREP,                  NONE,      ALL,   NONE,          ASSIGNED,  ALL);
        row(RECORD_BADGE,               NONE,      ALL,   NONE,          NONE,      ALL);
        row(RECORD_DAY_OF,              NONE,      ALL,   NONE,          NONE,      ALL);

        row(SIGNATURE_CAPTURE_HR,       NONE,      ALL,   NONE,          NONE,      ALL);
        row(SIGNATURE_SIGN_AS_INTERN,   OWN,       NONE,  NONE,          NONE,      ALL);

        // Parking reimbursement is deferred to §8, but the entity exists; keep it off the core
        // path with the permissions the old spec implied.
        row(REIMBURSEMENT_SUBMIT,       OWN,       NONE,  NONE,          NONE,      ALL);
        row(REIMBURSEMENT_APPROVE,      NONE,      ALL,   NONE,          ASSIGNED,  ALL);

        // §3: "Manage users & templates" is ADMIN only. HR previously held this via
        // requireRole(ADMIN, HR) on UserController, so any HR account could mint itself an
        // ADMIN — a privilege-escalation path.
        row(USER_MANAGE,                NONE,      NONE,  NONE,          NONE,      ALL);
        // Not a §3 row. §1 Stage 1 has HR creating the intern's account when acceptance comes
        // in, which USER_MANAGE (ADMIN-only) would block — so this is the narrow slice HR needs,
        // restricted server-side to creating INTERN accounts.
        row(INTERN_INVITE,              NONE,      ALL,   NONE,          NONE,      ALL);
        row(AUDIT_VIEW,                 NONE,      ALL,   NONE,          NONE,      ALL);

        verifyComplete();
    }

    private PermissionMatrix() {}

    private static void row(Action action, Scope intern, Scope hr, Scope serviceDesk,
                            Scope poc, Scope admin) {
        Map<Role, Scope> byRole = new EnumMap<>(Role.class);
        byRole.put(Role.INTERN, intern);
        byRole.put(Role.HR, hr);
        byRole.put(Role.SERVICE_DESK, serviceDesk);
        byRole.put(Role.POC, poc);
        byRole.put(Role.ADMIN, admin);
        TABLE.put(action, byRole);
    }

    /**
     * Fails fast at class-load if an Action has no row, so adding one to the enum without
     * deciding its permissions is a startup error rather than a silent deny.
     */
    private static void verifyComplete() {
        for (Action action : Action.values()) {
            if (!TABLE.containsKey(action)) {
                throw new IllegalStateException(
                    "PermissionMatrix has no row for " + action + " — add it to specs.md §3 and here");
            }
        }
    }

    public static Scope scopeOf(Role role, Action action) {
        return TABLE.get(action).get(role);
    }

    /** Could this role ever perform this action, on some resource? Drives UI capabilities. */
    public static boolean grants(Role role, Action action) {
        return scopeOf(role, action).granted();
    }
}
