package com.marta.onboarding.service;

import com.marta.onboarding.domain.*;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.DocumentType;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.TaskStatus;
import com.marta.onboarding.dto.readiness.Blocker;
import com.marta.onboarding.dto.readiness.Readiness;
import com.marta.onboarding.dto.video.OnboardingVideoResponse;
import com.marta.onboarding.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * BR-07: "Readiness requires: all blocking steps complete or waived, all required documents
 * approved, required forms submitted, required videos complete, and an onboarding date selected."
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReadinessServiceTest {

    @Mock private CaseRepository caseRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private FormRepository formRepository;
    @Mock private SignatureRequestRepository signatureRequestRepository;
    @Mock private VideoProgressService videoProgressService;
    @Mock private OnboardingDateSelectionRepository selectionRepository;

    @InjectMocks
    private ReadinessService readinessService;

    private Case testCase;
    private UUID caseId;

    @BeforeEach
    void setUp() {
        caseId = UUID.randomUUID();
        User intern = User.builder().id(UUID.randomUUID()).name("Alice Johnson").role(Role.INTERN).build();
        testCase = Case.builder().id(caseId).caseNumber("ONB-2026-0001").intern(intern).build();

        // Default: nothing outstanding anywhere.
        when(taskRepository.findByCaseId(caseId)).thenReturn(List.of());
        when(documentRepository.findByCaseIdAndRequiredTrue(caseId)).thenReturn(List.of());
        when(formRepository.findByCaseId(caseId)).thenReturn(List.of());
        when(signatureRequestRepository.findByCaseId(caseId)).thenReturn(List.of());
        when(videoProgressService.outstandingRequiredTitles(caseId)).thenReturn(List.of());
        when(videoProgressService.listWithProgress(caseId)).thenReturn(List.of());
        when(selectionRepository.findByCaseEntityId(caseId))
            .thenReturn(Optional.of(OnboardingDateSelection.builder().build()));
    }

    private Task step(String code, Role owner, TaskStatus status, boolean waived, Instant due) {
        return Task.builder()
            .id(UUID.randomUUID()).caseEntity(testCase).code(code).title(code)
            .ownerRole(owner).status(status).blocking(true).waived(waived).dueDate(due)
            .build();
    }

    private Document requiredDoc(DocumentStatus status) {
        return Document.builder()
            .id(UUID.randomUUID()).caseEntity(testCase)
            .type(DocumentType.ENROLLMENT_VERIFICATION).label("Enrollment Verification")
            .required(true).current(true).status(status)
            .build();
    }

    @Test
    @DisplayName("BR-07: everything satisfied means ready with no blockers")
    void br07_readyWhenNothingOutstanding() {
        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.ready()).isTrue();
        assertThat(result.blockers()).isEmpty();
    }

    @Test
    @DisplayName("BR-07: a missing onboarding date alone blocks readiness")
    void br07_missingDateBlocks() {
        when(selectionRepository.findByCaseEntityId(caseId)).thenReturn(Optional.empty());

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.ready()).isFalse();
        assertThat(result.blockers())
            .singleElement()
            .satisfies(b -> {
                assertThat(b.code()).isEqualTo("ONBOARDING_DATE");
                assertThat(b.kind()).isEqualTo(Blocker.BlockerKind.ONBOARDING_DATE);
            });
    }

    @Test
    @DisplayName("BR-07: an uploaded-but-unreviewed document is NOT done, and the blocker names HR")
    void br07_uploadedIsNotApproved() {
        // The old CaseResponse counted `received`, treating an unreviewed upload as complete.
        when(documentRepository.findByCaseIdAndRequiredTrue(caseId))
            .thenReturn(List.of(requiredDoc(DocumentStatus.UNDER_REVIEW)));

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.ready()).isFalse();
        assertThat(result.blockers()).singleElement().satisfies(b -> {
            assertThat(b.label()).contains("awaiting HR review");
            // Waiting on HR at this point, not the intern.
            assertThat(b.owner()).isEqualTo(Role.HR);
        });
    }

    @Test
    @DisplayName("BR-07: a rejected document blocks and points back at the intern")
    void br07_rejectedDocumentBlocksAndOwnerIsIntern() {
        when(documentRepository.findByCaseIdAndRequiredTrue(caseId))
            .thenReturn(List.of(requiredDoc(DocumentStatus.REJECTED)));

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.blockers()).singleElement().satisfies(b -> {
            assertThat(b.label()).contains("not accepted");
            assertThat(b.owner()).isEqualTo(Role.INTERN);
        });
    }

    @Test
    @DisplayName("BR-07: a waived step counts as satisfied")
    void br07_waivedStepDoesNotBlock() {
        // "all blocking steps complete **or waived**" — which is why Task.waived exists.
        when(taskRepository.findByCaseId(caseId)).thenReturn(List.of(
            step("IT_REQUEST_LAPTOP", Role.SERVICE_DESK, TaskStatus.NOT_STARTED, true, null)));

        assertThat(readinessService.evaluate(testCase).ready()).isTrue();
    }

    @Test
    @DisplayName("BR-07: a non-blocking step never holds up readiness")
    void br07_nonBlockingStepIgnored() {
        Task optional = step("OPTIONAL", Role.HR, TaskStatus.NOT_STARTED, false, null);
        optional.setBlocking(false);
        when(taskRepository.findByCaseId(caseId)).thenReturn(List.of(optional));

        assertThat(readinessService.evaluate(testCase).ready()).isTrue();
    }

    @Test
    @DisplayName("§10 #5: a step blocker names the owning role, so it is actionable")
    void stepBlockerNamesTheOwner() {
        when(taskRepository.findByCaseId(caseId)).thenReturn(List.of(
            step("IT_REQUEST_LAPTOP", Role.SERVICE_DESK, TaskStatus.NOT_STARTED, false,
                Instant.now().plus(3, ChronoUnit.DAYS))));

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.blockers()).singleElement().satisfies(b -> {
            assertThat(b.owner()).isEqualTo(Role.SERVICE_DESK);
            assertThat(b.kind()).isEqualTo(Blocker.BlockerKind.SETUP_STEP);
            assertThat(b.overdue()).isFalse();
            assertThat(b.dueDate()).isNotNull();
        });
    }

    @Test
    @DisplayName("Blockers are ordered overdue-first, then by due date")
    void blockersSortedByUrgency() {
        when(taskRepository.findByCaseId(caseId)).thenReturn(List.of(
            step("LATER", Role.HR, TaskStatus.NOT_STARTED, false, Instant.now().plus(9, ChronoUnit.DAYS)),
            step("OVERDUE", Role.SERVICE_DESK, TaskStatus.NOT_STARTED, false, Instant.now().minus(2, ChronoUnit.DAYS)),
            step("SOON", Role.HR, TaskStatus.NOT_STARTED, false, Instant.now().plus(1, ChronoUnit.DAYS))));

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.blockers()).extracting(Blocker::label)
            .startsWith("OVERDUE", "SOON", "LATER");
        assertThat(result.blockers().get(0).overdue()).isTrue();
    }

    @Test
    @DisplayName("BR-06: an outstanding required video blocks readiness")
    void br06_outstandingVideoBlocks() {
        when(videoProgressService.outstandingRequiredTitles(caseId))
            .thenReturn(List.of("IT Security Awareness"));

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.ready()).isFalse();
        assertThat(result.blockers()).anySatisfy(b -> {
            assertThat(b.kind()).isEqualTo(Blocker.BlockerKind.VIDEO);
            assertThat(b.label()).contains("IT Security Awareness");
        });
    }

    @Test
    @DisplayName("An incomplete form blocks readiness")
    void incompleteFormBlocks() {
        when(formRepository.findByCaseId(caseId)).thenReturn(List.of(
            Form.builder().id(UUID.randomUUID()).caseEntity(testCase)
                .formType("EMERGENCY_CONTACT").title("Emergency contact").completed(false).build()));

        Readiness result = readinessService.evaluate(testCase);

        assertThat(result.ready()).isFalse();
        assertThat(result.blockers()).anySatisfy(b ->
            assertThat(b.kind()).isEqualTo(Blocker.BlockerKind.FORM));
    }

    @Test
    @DisplayName("percentComplete is a hint alongside the blockers, never instead of them")
    void percentAccompaniesBlockers() {
        when(taskRepository.findByCaseId(caseId)).thenReturn(List.of(
            step("DONE", Role.HR, TaskStatus.COMPLETED, false, null),
            step("PENDING", Role.SERVICE_DESK, TaskStatus.NOT_STARTED, false, null)));

        Readiness result = readinessService.evaluate(testCase);

        // 1 of 2 steps plus the selected date = 2 of 3.
        assertThat(result.percentComplete()).isEqualTo(67);
        assertThat(result.blockers()).isNotEmpty();
    }
}
