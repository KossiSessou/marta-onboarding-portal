package com.marta.onboarding.policy;

import com.marta.onboarding.domain.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.marta.onboarding.policy.Action.*;
import static com.marta.onboarding.policy.Scope.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Asserts {@link PermissionMatrix} against specs.md §3, cell by cell.
 *
 * §10 #7 asks for "a test per role per endpoint". Now that the matrix is data rather than
 * branching logic, the table can be verified exhaustively — every Action × every Role — which is
 * what catches drift. Endpoint-level coverage (that each route consults the right Action) rides
 * on top of this.
 *
 * The expectations below are transcribed from §3 independently of PermissionMatrix's own
 * declaration order, so a typo in one does not silently match the other.
 */
class PermissionMatrixTableTest {

    /** §3, read left to right. Any Action absent here fails the completeness check below. */
    private static final Map<Action, Map<Role, Scope>> SPEC = new EnumMap<>(Action.class);

    private static void spec(Action action, Scope intern, Scope hr, Scope sd, Scope poc, Scope admin) {
        Map<Role, Scope> row = new EnumMap<>(Role.class);
        row.put(Role.INTERN, intern);
        row.put(Role.HR, hr);
        row.put(Role.SERVICE_DESK, sd);
        row.put(Role.POC, poc);
        row.put(Role.ADMIN, admin);
        SPEC.put(action, row);
    }

    static {
        //   Action                     INTERN     HR     SERVICE_DESK   POC        ADMIN
        spec(CASE_VIEW_PROGRESS,        OWN,       ALL,   ALL,           ASSIGNED,  ALL);
        spec(CASE_VIEW_DETAIL,          OWN,       ALL,   NONE,          NONE,      ALL);
        spec(CASE_CREATE,               NONE,      ALL,   NONE,          NONE,      ALL);
        spec(CASE_EDIT,                 NONE,      ALL,   NONE,          NONE,      ALL);
        spec(CASE_COMPLETE,             NONE,      ALL,   NONE,          NONE,      ALL);
        spec(DOCUMENT_UPLOAD,           OWN,       ALL,   NONE,          NONE,      ALL);
        spec(DOCUMENT_REVIEW,           NONE,      ALL,   NONE,          NONE,      ALL);
        spec(DOCUMENT_DELETE,           NONE,      ALL,   NONE,          NONE,      ALL);
        spec(FORM_SUBMIT,               OWN,       NONE,  NONE,          NONE,      ALL);
        spec(FORM_VIEW,                 OWN,       ALL,   NONE,          NONE,      ALL);
        spec(WATCH_VIDEO,               OWN,       NONE,  NONE,          NONE,      ALL);
        spec(PUBLISH_DATE,              NONE,      ALL,   NONE,          NONE,      ALL);
        spec(SELECT_DATE,               OWN,       ALL,   NONE,          NONE,      ALL);
        spec(TASK_VIEW,                 OWN,       ALL,   ALL,           ASSIGNED,  ALL);
        spec(TASK_UPDATE,               NONE,      ALL,   ALL,           ASSIGNED,  ALL);
        spec(TASK_CREATE,               NONE,      ALL,   NONE,          NONE,      ALL);
        spec(TASK_DELETE,               NONE,      ALL,   NONE,          NONE,      ALL);
        spec(MARK_SETUP,                NONE,      ALL,   ALL,           NONE,      ALL);
        spec(MARK_PREP,                 NONE,      ALL,   NONE,          ASSIGNED,  ALL);
        spec(RECORD_BADGE,              NONE,      ALL,   NONE,          NONE,      ALL);
        spec(RECORD_DAY_OF,             NONE,      ALL,   NONE,          NONE,      ALL);
        spec(SIGNATURE_CAPTURE_HR,      NONE,      ALL,   NONE,          NONE,      ALL);
        spec(SIGNATURE_SIGN_AS_INTERN,  OWN,       NONE,  NONE,          NONE,      ALL);
        spec(REIMBURSEMENT_SUBMIT,      OWN,       NONE,  NONE,          NONE,      ALL);
        spec(REIMBURSEMENT_APPROVE,     NONE,      ALL,   NONE,          ASSIGNED,  ALL);
        spec(USER_MANAGE,               NONE,      NONE,  NONE,          NONE,      ALL);
        // §1 Stage 1 has HR inviting the intern, which USER_MANAGE (ADMIN-only) would block.
        spec(INTERN_INVITE,             NONE,      ALL,   NONE,          NONE,      ALL);
        spec(AUDIT_VIEW,                NONE,      ALL,   NONE,          NONE,      ALL);
    }

    @Test
    @DisplayName("Every Action has an expectation here, so new actions cannot slip in untested")
    void everyActionIsSpecified() {
        Set<Action> missing = java.util.Arrays.stream(Action.values())
            .filter(a -> !SPEC.containsKey(a))
            .collect(Collectors.toSet());

        assertThat(missing)
            .as("Actions with no §3 expectation in this test")
            .isEmpty();
    }

    @ParameterizedTest(name = "§3 matrix holds for {0}")
    @EnumSource(Role.class)
    void matrixMatchesSpec(Role role) {
        for (Map.Entry<Action, Map<Role, Scope>> entry : SPEC.entrySet()) {
            Action action = entry.getKey();
            Scope expected = entry.getValue().get(role);

            assertThat(PermissionMatrix.scopeOf(role, action))
                .as("§3: %s for %s", action, role)
                .isEqualTo(expected);
        }
    }

    @Test
    @DisplayName("§3.1: Service Desk gets wide progress but no detail — the queue-vs-PII split")
    void serviceDeskSeesProgressNotDetail() {
        // "Collapsing them into one action is the mistake that produces either a useless queue
        // or a PII leak."
        assertThat(PermissionMatrix.scopeOf(Role.SERVICE_DESK, CASE_VIEW_PROGRESS)).isEqualTo(ALL);
        assertThat(PermissionMatrix.scopeOf(Role.SERVICE_DESK, CASE_VIEW_DETAIL)).isEqualTo(NONE);
        assertThat(PermissionMatrix.scopeOf(Role.SERVICE_DESK, FORM_VIEW)).isEqualTo(NONE);
    }

    @Test
    @DisplayName("§3.1: POC sees assigned progress, never document or form contents")
    void pocSeesProgressNotDetail() {
        assertThat(PermissionMatrix.scopeOf(Role.POC, CASE_VIEW_PROGRESS)).isEqualTo(ASSIGNED);
        assertThat(PermissionMatrix.scopeOf(Role.POC, CASE_VIEW_DETAIL)).isEqualTo(NONE);
        assertThat(PermissionMatrix.scopeOf(Role.POC, DOCUMENT_UPLOAD)).isEqualTo(NONE);
    }

    @Test
    @DisplayName("§3: only ADMIN manages users — HR must not be able to mint an ADMIN")
    void userManagementIsAdminOnly() {
        for (Role role : Role.values()) {
            assertThat(PermissionMatrix.grants(role, USER_MANAGE))
                .as("USER_MANAGE for %s", role)
                .isEqualTo(role == Role.ADMIN);
        }

        // HR still needs to invite interns; that grant is separate and cannot create staff.
        assertThat(PermissionMatrix.grants(Role.HR, INTERN_INVITE)).isTrue();
        assertThat(PermissionMatrix.grants(Role.HR, USER_MANAGE)).isFalse();
    }

    @Test
    @DisplayName("§2: ADMIN is a superset — it holds every capability")
    void adminHoldsEverything() {
        for (Action action : Action.values()) {
            assertThat(PermissionMatrix.grants(Role.ADMIN, action))
                .as("ADMIN should hold %s", action)
                .isTrue();
        }
    }

    @Test
    @DisplayName("Intern attestations stay with the intern: HR cannot submit forms or mark videos watched")
    void internAttestationsAreNotDelegatedToHr() {
        // Doing these on the intern's behalf would falsify a record they are attesting to.
        assertThat(PermissionMatrix.grants(Role.HR, FORM_SUBMIT)).isFalse();
        assertThat(PermissionMatrix.grants(Role.HR, WATCH_VIDEO)).isFalse();
        assertThat(PermissionMatrix.grants(Role.HR, SIGNATURE_SIGN_AS_INTERN)).isFalse();
    }

    @Test
    @DisplayName("§5.2: HR can override an onboarding date selection")
    void hrCanOverrideDateSelection() {
        // The old Authorizer required role == INTERN, so HR could not override at all, while
        // buildCapabilities told the UI they could.
        assertThat(PermissionMatrix.grants(Role.HR, SELECT_DATE)).isTrue();
        assertThat(PermissionMatrix.scopeOf(Role.INTERN, SELECT_DATE)).isEqualTo(OWN);
    }
}
