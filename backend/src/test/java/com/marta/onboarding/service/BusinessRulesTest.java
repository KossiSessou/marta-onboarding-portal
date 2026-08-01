package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.dto.cases.CaseResponse;
import com.marta.onboarding.dto.cases.CreateCaseRequest;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

/**
 * specs.md §7.1: "Each BR-xx maps to at least one test named after it." Test names follow
 * that convention so the mapping is mechanically checkable.
 */
@ExtendWith(MockitoExtension.class)
class BusinessRulesTest {

    private static final ZoneId MARTA_ZONE = ZoneId.of("America/New_York");

    @Mock private CaseRepository caseRepository;
    @Mock private UserRepository userRepository;
    @Mock private CohortRepository cohortRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private SignatureRequestRepository signatureRequestRepository;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;
    @Mock private ReadinessService readinessService;
    @Mock private OnboardingDateSelectionRepository onboardingDateSelectionRepository;
    @Mock private OrientationChecklistRepository orientationChecklistRepository;

    @InjectMocks
    private CaseService caseService;

    private User internUser;
    private UUID internId;

    @BeforeEach
    void setUp() {
        internId = UUID.randomUUID();
        internUser = User.builder()
            .id(internId)
            .email("alice@example.com")
            .name("Alice Johnson")
            .role(Role.INTERN)
            .active(true)
            .build();
    }

    /** toResponse() evaluates readiness, so every create-path test needs it stubbed. */
    private void stubReadiness() {
        lenient().when(readinessService.evaluate(any(Case.class)))
            .thenReturn(new com.marta.onboarding.dto.readiness.Readiness(false, 0, List.of()));
    }

    private CreateCaseRequest requestFor(LocalDate start) {
        CreateCaseRequest request = new CreateCaseRequest();
        request.setTitle("Summer Internship Case");
        request.setInternId(internId);
        request.setSchool("Clayton State University");
        request.setDepartment("Technology");
        request.setInternshipStartDate(start);
        request.setOfferAcceptedAt(Instant.now());
        return request;
    }

    /** Captures the tasks CaseService attaches, keyed by §5.5 code. */
    private Map<String, Task> createAndCaptureTasks(CreateCaseRequest request) {
        stubReadiness();
        when(userRepository.findById(internId)).thenReturn(Optional.of(internUser));
        when(caseRepository.existsActiveCaseForIntern(internId)).thenReturn(false);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> {
            Case c = invocation.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            return c;
        });

        caseService.create(request);

        var captor = org.mockito.ArgumentCaptor.forClass(Case.class);
        verify(caseRepository, atLeastOnce()).save(captor.capture());
        List<Task> tasks = captor.getAllValues().stream()
            .flatMap(c -> c.getTasks().stream())
            .toList();

        return tasks.stream().collect(Collectors.toMap(
            Task::getCode, Function.identity(), (a, b) -> a));
    }

    @Test
    @DisplayName("BR-01: offerAcceptedAt is recorded on the case at creation")
    void br01_offerAcceptanceIsRecorded() {
        stubReadiness();
        when(userRepository.findById(internId)).thenReturn(Optional.of(internUser));
        when(caseRepository.existsActiveCaseForIntern(internId)).thenReturn(false);
        when(caseRepository.save(any(Case.class))).thenAnswer(inv -> {
            Case c = inv.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            return c;
        });

        CreateCaseRequest request = requestFor(LocalDate.now().plusMonths(2));
        CaseResponse response = caseService.create(request);

        assertThat(response.getOfferAcceptedAt()).isEqualTo(request.getOfferAcceptedAt());
        assertThat(response.getSchool()).isEqualTo("Clayton State University");
        assertThat(response.getDepartment()).isEqualTo("Technology");
        assertThat(response.getInternshipStartDate()).isEqualTo(request.getInternshipStartDate());
    }

    @Test
    @DisplayName("BR-02: a second non-terminal case for the same intern is rejected")
    void br02_oneActiveCasePerIntern() {
        when(userRepository.findById(internId)).thenReturn(Optional.of(internUser));
        when(caseRepository.existsActiveCaseForIntern(internId)).thenReturn(true);

        assertThatThrownBy(() -> caseService.create(requestFor(LocalDate.now().plusMonths(2))))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("already has an active onboarding case");

        verify(caseRepository, never()).save(any(Case.class));
    }

    @Test
    @DisplayName("BR-04: all four §5.5 setup steps are created at case creation, each with its owner")
    void br04_setupStepsCreatedWithOwnersAtCreation() {
        Map<String, Task> byCode = createAndCaptureTasks(requestFor(LocalDate.now().plusMonths(2)));

        // Codes, not titles — titles are display strings and were never reliable join keys.
        assertThat(byCode).containsOnlyKeys(
            "IT_REQUEST_LAPTOP",
            "IT_ACTIVATE_WORK_EMAIL",
            "IT_SUBMIT_BREEZE_CARD_REQUEST",
            "HR_APPLY_FOR_BADGE");

        // The owner is the whole point: without it Service Desk cannot filter a queue and
        // TASK_UPDATE denies them every write.
        assertThat(byCode.get("IT_REQUEST_LAPTOP").getOwnerRole()).isEqualTo(Role.SERVICE_DESK);
        assertThat(byCode.get("IT_ACTIVATE_WORK_EMAIL").getOwnerRole()).isEqualTo(Role.SERVICE_DESK);
        assertThat(byCode.get("IT_SUBMIT_BREEZE_CARD_REQUEST").getOwnerRole()).isEqualTo(Role.SERVICE_DESK);
        assertThat(byCode.get("HR_APPLY_FOR_BADGE").getOwnerRole()).isEqualTo(Role.HR);

        // The code must no longer be smuggled through `description`.
        assertThat(byCode.values()).allSatisfy(t -> assertThat(t.getDescription()).isNull());
    }

    @Test
    @DisplayName("§6: setup request goes to Service Desk as a digest, badge request to HR — never to the intern")
    void stage3NotificationsGoToTheOwningTeams() {
        stubReadiness();
        User serviceDesk = User.builder().id(UUID.randomUUID()).name("SD Lead")
            .email("sd@marta.com").role(Role.SERVICE_DESK).build();
        User hr = User.builder().id(UUID.randomUUID()).name("HR Director")
            .email("hr@marta.com").role(Role.HR).build();

        when(userRepository.findById(internId)).thenReturn(Optional.of(internUser));
        when(caseRepository.existsActiveCaseForIntern(internId)).thenReturn(false);
        when(userRepository.findByRole(Role.SERVICE_DESK)).thenReturn(List.of(serviceDesk));
        when(userRepository.findByRole(Role.HR)).thenReturn(List.of(hr));
        when(caseRepository.save(any(Case.class))).thenAnswer(inv -> {
            Case c = inv.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            return c;
        });

        caseService.create(requestFor(LocalDate.now().plusMonths(2)));

        // §6 #2: one digest to Service Desk, listing all three IT items. This previously went to
        // the intern, telling them to do Service Desk's work.
        var setupBody = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(notificationService).enqueue(
            eq(serviceDesk.getId()), anyString(), setupBody.capture(),
            eq(NotificationCategory.SERVICE_DESK_SETUP_REQUESTED), any(), any(), any(), anyString());
        assertThat(setupBody.getValue())
            .contains("Request laptop")
            .contains("Activate work email account")
            .contains("Submit Breeze Card request");

        // §6 #3: to HR. This was never sent at all.
        verify(notificationService).enqueue(
            eq(hr.getId()), anyString(), anyString(),
            eq(NotificationCategory.HR_BADGE_APPLICATION_REQUESTED), any(), any(), any(), anyString());

        // §8 cuts the second email at acceptance: activation is issued once, by UserService.
        verify(notificationService, never()).enqueue(
            eq(internId), anyString(), anyString(),
            eq(NotificationCategory.ACCOUNT_ACTIVATION), any(), any(), any(), any());
    }

    @Test
    @DisplayName("§1 Stage 2: creating a case seeds the intern's own work, so their screen is not empty")
    void stage2WorkIsSeededAtCreation() {
        stubReadiness();
        when(userRepository.findById(internId)).thenReturn(Optional.of(internUser));
        when(caseRepository.existsActiveCaseForIntern(internId)).thenReturn(false);
        when(caseRepository.save(any(Case.class))).thenAnswer(inv -> {
            Case c = inv.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            return c;
        });

        caseService.create(requestFor(LocalDate.now().plusMonths(2)));

        // Nothing created documents before, so the upload/review pipeline was unreachable for a
        // real case and BR-07's "all required documents approved" was vacuously true.
        var docs = org.mockito.ArgumentCaptor.forClass(com.marta.onboarding.domain.Document.class);
        verify(documentRepository, times(5)).save(docs.capture());
        assertThat(docs.getAllValues())
            .extracting(com.marta.onboarding.domain.Document::getType)
            .containsExactlyInAnyOrder(
                com.marta.onboarding.domain.enums.DocumentType.ENROLLMENT_VERIFICATION,
                com.marta.onboarding.domain.enums.DocumentType.UNIVERSITY_INTERNSHIP_AGREEMENT,
                com.marta.onboarding.domain.enums.DocumentType.UNOFFICIAL_TRANSCRIPT,
                com.marta.onboarding.domain.enums.DocumentType.WORK_AUTHORIZATION,
                com.marta.onboarding.domain.enums.DocumentType.LEARNING_OBJECTIVES);

        // All inbound and required — the intern provides them, and they gate readiness.
        assertThat(docs.getAllValues()).allSatisfy(d -> {
            assertThat(d.isRequired()).isTrue();
            assertThat(d.getDirection())
                .isEqualTo(com.marta.onboarding.domain.enums.DocumentDirection.INBOUND);
            assertThat(d.getStatus())
                .isEqualTo(com.marta.onboarding.domain.enums.DocumentStatus.PENDING_UPLOAD);
        });

        // §8 keeps the Stage 2 acknowledgements in scope; one per SignatureType.
        var sigs = org.mockito.ArgumentCaptor.forClass(com.marta.onboarding.domain.SignatureRequest.class);
        verify(signatureRequestRepository,
            times(com.marta.onboarding.domain.enums.SignatureType.values().length)).save(sigs.capture());
        assertThat(sigs.getAllValues())
            .extracting(com.marta.onboarding.domain.SignatureRequest::getSignatureType)
            .containsExactlyInAnyOrder(com.marta.onboarding.domain.enums.SignatureType.values());
        assertThat(sigs.getAllValues()).allSatisfy(sg -> {
            assertThat(sg.isSigned()).isFalse();
            assertThat(sg.getSignerName()).isEqualTo("Alice Johnson");
        });
    }

    @Test
    @DisplayName("BR-03: deadlines derive from the internship start date, offset and weekend-rolled")
    void br03_deadlinesDeriveFromInternshipStartDate() {
        // Far enough out that the today+2 clamp does not apply.
        LocalDate start = LocalDate.now().plusMonths(6);
        Map<String, Task> byCode = createAndCaptureTasks(requestFor(start));

        LocalDate laptopDue = localDateOf(byCode.get("IT_REQUEST_LAPTOP").getDueDate());
        LocalDate badgeDue = localDateOf(byCode.get("HR_APPLY_FOR_BADGE").getDueDate());

        assertThat(laptopDue).isEqualTo(rollForward(start.minusDays(7)));
        assertThat(badgeDue).isEqualTo(rollForward(start.minusDays(5)));

        // §7.2: users never type a due date, and none may land on a weekend.
        assertThat(byCode.values()).allSatisfy(t ->
            assertThat(localDateOf(t.getDueDate()).getDayOfWeek())
                .isNotIn(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
    }

    @Test
    @DisplayName("BR-03: a start date in the past clamps deadlines to today+2, not into the past")
    void br03_pastStartDateClampsForward() {
        // V7 anchored on created_at - 7 days, so every backfilled step was instantly overdue
        // and the hourly overdue job emailed about it forever.
        Map<String, Task> byCode = createAndCaptureTasks(requestFor(LocalDate.now().minusMonths(1)));

        LocalDate floor = LocalDate.now(MARTA_ZONE).plusDays(1);
        assertThat(byCode.values()).allSatisfy(t ->
            assertThat(localDateOf(t.getDueDate())).isAfterOrEqualTo(floor));
    }

    private LocalDate localDateOf(Instant instant) {
        return instant.atZone(MARTA_ZONE).toLocalDate();
    }

    private LocalDate rollForward(LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY) return date.plusDays(2);
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) return date.plusDays(1);
        return date;
    }
}
