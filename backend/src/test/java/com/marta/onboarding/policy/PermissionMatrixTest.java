package com.marta.onboarding.policy;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.TaskRepository;
import com.marta.onboarding.exception.UnauthenticatedException;
import com.marta.onboarding.exception.UnauthorizedException;
import com.marta.onboarding.security.UserDetailsImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionMatrixTest {

    @Mock
    private CaseRepository caseRepository;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private Authorizer authorizer;

    private UUID caseId;
    private UUID internId;
    private UUID serviceDeskId;

    @BeforeEach
    void setUp() {
        caseId = UUID.randomUUID();
        internId = UUID.randomUUID();
        serviceDeskId = UUID.randomUUID();

        User internUser = User.builder().id(internId).email("intern@marta.com").role(Role.INTERN).build();
        Case testCase = Case.builder().id(caseId).intern(internUser).build();

        lenient().when(caseRepository.findById(caseId)).thenReturn(Optional.of(testCase));
    }

    @AfterEach
    void clearSecurityContext() {
        // SecurityContextHolder is a ThreadLocal — without this, whichever test ran last
        // leaks its principal into the next one, and any test asserting on an anonymous
        // context silently passes for the wrong reason.
        SecurityContextHolder.clearContext();
    }

    private void mockSecurityContext(UUID userId, Role role) {
        User user = User.builder()
            .id(userId)
            .email("user@marta.com")
            .role(role)
            .passwordHash("hashed")
            .active(true)
            .build();

        UserDetailsImpl userDetails = UserDetailsImpl.fromUser(user);

        UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("Service Desk: Has wide CASE_VIEW_PROGRESS access for all cases, but NO CASE_VIEW_DETAIL (no PII)")
    void testServiceDeskViewPermissions() {
        mockSecurityContext(serviceDeskId, Role.SERVICE_DESK);

        // Service Desk can see high level progress of all cases
        assertThat(authorizer.can(Action.CASE_VIEW_PROGRESS, caseId)).isTrue();

        // Service Desk cannot view detailed PII/documents (narrow view)
        assertThat(authorizer.can(Action.CASE_VIEW_DETAIL, caseId)).isFalse();
    }

    @Test
    @DisplayName("Intern: Has CASE_VIEW_PROGRESS and CASE_VIEW_DETAIL for their own case")
    void testInternOwnCasePermissions() {
        mockSecurityContext(internId, Role.INTERN);

        assertThat(authorizer.can(Action.CASE_VIEW_PROGRESS, caseId)).isTrue();
        assertThat(authorizer.can(Action.CASE_VIEW_DETAIL, caseId)).isTrue();
    }

    @Test
    @DisplayName("HR & Admin: Have wide access to CASE_VIEW_PROGRESS and CASE_VIEW_DETAIL for all cases")
    void testHrAndAdminPermissions() {
        UUID hrId = UUID.randomUUID();
        mockSecurityContext(hrId, Role.HR);

        assertThat(authorizer.can(Action.CASE_VIEW_PROGRESS, caseId)).isTrue();
        assertThat(authorizer.can(Action.CASE_VIEW_DETAIL, caseId)).isTrue();

        UUID adminId = UUID.randomUUID();
        mockSecurityContext(adminId, Role.ADMIN);

        assertThat(authorizer.can(Action.CASE_VIEW_PROGRESS, caseId)).isTrue();
        assertThat(authorizer.can(Action.CASE_VIEW_DETAIL, caseId)).isTrue();
    }

    private UUID stubTask(Role ownerRole) {
        UUID taskId = UUID.randomUUID();
        Case owningCase = caseRepository.findById(caseId).orElseThrow();
        Task task = Task.builder()
            .id(taskId)
            .caseEntity(owningCase)
            .code("IT_REQUEST_LAPTOP")
            .title("Request laptop")
            .ownerRole(ownerRole)
            .build();
        lenient().when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        return taskId;
    }

    @Test
    @DisplayName("§3 Mark setup step: Service Desk may clear its own steps but not HR's")
    void testServiceDeskCanOnlyUpdateItsOwnSteps() {
        mockSecurityContext(serviceDeskId, Role.SERVICE_DESK);

        // Previously TASK_UPDATE resolved to `HR || isAssignedTo`, so Service Desk was denied
        // every write while buildCapabilities advertised TASK_UPDATE and the queue rendered
        // the control enabled — the mark-complete silently 403'd.
        assertThat(authorizer.canUpdateTask(stubTask(Role.SERVICE_DESK))).isTrue();

        // Badge application is HR's step (§5.5), not theirs.
        assertThat(authorizer.canUpdateTask(stubTask(Role.HR))).isFalse();
    }

    @Test
    @DisplayName("§3 Mark supervisor prep step: POC may update own-role steps on assigned cases only")
    void testPocCanOnlyUpdateOwnPrepStepsOnAssignedCases() {
        UUID pocId = UUID.randomUUID();
        mockSecurityContext(pocId, Role.POC);

        // Not the assigned POC on this case: the case's pocUser is unset in setUp().
        assertThat(authorizer.canUpdateTask(stubTask(Role.POC))).isFalse();

        // Assign them, and the same step becomes theirs to update.
        caseRepository.findById(caseId).orElseThrow()
            .setPocUser(User.builder().id(pocId).role(Role.POC).build());

        assertThat(authorizer.canUpdateTask(stubTask(Role.POC))).isTrue();
        assertThat(authorizer.canUpdateTask(stubTask(Role.SERVICE_DESK))).isFalse();
    }

    @Test
    @DisplayName("Interns never drive task status; their work has its own actions in §3")
    void testInternCannotUpdateTasks() {
        mockSecurityContext(internId, Role.INTERN);

        assertThat(authorizer.canUpdateTask(stubTask(Role.INTERN))).isFalse();
        assertThat(authorizer.canUpdateTask(stubTask(Role.SERVICE_DESK))).isFalse();
    }

    @Test
    @DisplayName("No identity: throws UnauthenticatedException (401), not UnauthorizedException (403)")
    void testAnonymousRequestIsUnauthenticatedNotForbidden() {
        SecurityContextHolder.clearContext();

        // The browser client only refreshes its token on 401. If a missing identity maps to
        // 403, every session dies silently at access-token expiry with no way back.
        assertThatThrownBy(() -> authorizer.currentUser())
            .isInstanceOf(UnauthenticatedException.class);

        assertThatThrownBy(() -> authorizer.require(Action.CASE_VIEW_PROGRESS, caseId))
            .isInstanceOf(UnauthenticatedException.class);
    }

    @Test
    @DisplayName("Known identity, denied action: throws UnauthorizedException (403)")
    void testAuthenticatedButDeniedIsForbidden() {
        mockSecurityContext(serviceDeskId, Role.SERVICE_DESK);

        // Service Desk is authenticated, so a denial here is genuinely 403 — refreshing
        // the token would not help and must not be attempted.
        assertThatThrownBy(() -> authorizer.require(Action.CASE_VIEW_DETAIL, caseId))
            .isInstanceOf(UnauthorizedException.class);
    }
}
