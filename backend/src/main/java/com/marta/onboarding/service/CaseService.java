package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Cohort;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.TaskStatus;
import com.marta.onboarding.dto.cases.CaseResponse;
import com.marta.onboarding.dto.cases.CreateCaseRequest;
import com.marta.onboarding.dto.cases.UpdateCaseRequest;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class CaseService {

    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final CohortRepository cohortRepository;
    private final TaskRepository taskRepository;
    private final DocumentRepository documentRepository;
    private final SignatureRequestRepository signatureRequestRepository;
    private final NotificationService notificationService;

    private static final AtomicInteger caseCounter = new AtomicInteger(1);

    @Transactional(readOnly = true)
    public Page<CaseResponse> listByIntern(UUID internId, Pageable pageable) {
        return caseRepository.findByInternIdAndIsTemplateFalse(internId, pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> listByCohort(UUID cohortId, Pageable pageable) {
        return caseRepository.findByCohortIdAndIsTemplateFalse(cohortId, pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> listByAssignee(UUID userId, Pageable pageable) {
        return caseRepository.findAssignedCases(userId, pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> listOpen(Pageable pageable) {
        return caseRepository.findOpenCases(pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> listTemplates(Pageable pageable) {
        return caseRepository.findByIsTemplateTrue(pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public CaseResponse getById(java.util.UUID id) {
        Case caseEntity = caseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", id));
        return toResponse(caseEntity);
    }

    @Transactional
    public CaseResponse create(CreateCaseRequest request) {
        User intern = userRepository.findById(request.getInternId())
            .orElseThrow(() -> new ResourceNotFoundException("Intern", "id", request.getInternId()));
        Cohort cohort = cohortRepository.findById(request.getCohortId())
            .orElseThrow(() -> new ResourceNotFoundException("Cohort", "id", request.getCohortId()));

        String caseNumber = generateCaseNumber();

        Case caseEntity = Case.builder()
            .caseNumber(caseNumber)
            .title(request.getTitle())
            .description(request.getDescription())
            .priority(request.getPriority())
            .intern(intern)
            .cohort(cohort)
            .dueDate(request.getDueDate())
            .offerAcceptedAt(request.getOfferAcceptedAt())
            .build();

        Case saved = caseRepository.save(caseEntity);

        // BR-04: Create setup steps at case creation (§5.5)
        createSetupTasks(saved, cohort);

        // §6: Send notifications
        // ACCOUNT_ACTIVATION
        notificationService.sendNotification(
            intern.getId(),
            "Welcome to MARTA Technology",
            "Your onboarding case " + caseNumber + " has been created. Please activate your account to get started.",
            NotificationCategory.ACCOUNT_ACTIVATION,
            NotificationChannel.EMAIL,
            "Case",
            saved.getId()
        );
        // SERVICE_DESK_SETUP_REQUESTED
        notificationService.sendNotification(
            intern.getId(),
            "IT setup required",
            "Please complete the IT setup steps in your onboarding checklist.",
            NotificationCategory.SERVICE_DESK_SETUP_REQUESTED,
            NotificationChannel.EMAIL,
            "Case",
            saved.getId()
        );

        return toResponse(saved);
    }

    @Transactional
    public CaseResponse update(java.util.UUID id, UpdateCaseRequest request) {
        Case caseEntity = caseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", id));

        if (request.getTitle() != null) caseEntity.setTitle(request.getTitle());
        if (request.getDescription() != null) caseEntity.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            caseEntity.setStatus(request.getStatus());
            if (request.getStatus() == CaseStatus.COMPLETE || request.getStatus() == CaseStatus.WITHDRAWN) {
                caseEntity.setCompletedAt(Instant.now());
            }
        }
        if (request.getPriority() != null) caseEntity.setPriority(request.getPriority());
        if (request.getDueDate() != null) caseEntity.setDueDate(request.getDueDate());

        return toResponse(caseRepository.save(caseEntity));
    }

    @Transactional
    public void delete(java.util.UUID id) {
        if (!caseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Case", "id", id);
        }
        caseRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public long countByStatus(CaseStatus status) {
        return caseRepository.countByStatus(status);
    }

    private String generateCaseNumber() {
        long total = caseRepository.count() + 1;
        return String.format("ONB-%d-%04d", java.time.Year.now().getValue(), total);
    }

    private CaseResponse toResponse(Case c) {
        int totalTasks = (int) taskRepository.countByCaseId(c.getId());
        int completedTasks = (int) taskRepository.countByCaseIdAndStatus(c.getId(), com.marta.onboarding.domain.enums.TaskStatus.COMPLETED);
        int totalDocs = (int) documentRepository.countByCaseId(c.getId());
        int receivedDocs = (int) documentRepository.countByCaseIdAndReceivedTrue(c.getId());
        int totalSigs = (int) signatureRequestRepository.countByCaseId(c.getId());
        int signedSigs = (int) signatureRequestRepository.countByCaseIdAndSignedTrue(c.getId());

        return CaseResponse.builder()
            .id(c.getId())
            .caseNumber(c.getCaseNumber())
            .title(c.getTitle())
            .description(c.getDescription())
            .status(c.getStatus())
            .priority(c.getPriority())
            .internId(c.getIntern().getId())
            .internName(c.getIntern().getName())
            .cohortId(c.getCohort().getId())
            .cohortName(c.getCohort().getName())
            .isTemplate(c.isTemplate())
            .dueDate(c.getDueDate())
            .offerAcceptedAt(c.getOfferAcceptedAt())
            .completedAt(c.getCompletedAt())
            .createdAt(c.getCreatedAt())
            .totalTasks(totalTasks)
            .completedTasks(completedTasks)
            .totalDocuments(totalDocs)
            .receivedDocuments(receivedDocs)
            .totalSignatures(totalSigs)
            .signedSignatures(signedSigs)
            .allDocumentsReceived(totalDocs > 0 && receivedDocs == totalDocs)
            .allTasksCompleted(totalTasks > 0 && completedTasks == totalTasks)
            .build();
    }

    /**
     * BR-04: Setup steps are created and notified at case creation, not gated on document approval.
     * Spec §5.5: Four named steps with owners and anchors.
     */
    private void createSetupTasks(Case caseEntity, Cohort cohort) {
        LocalDate startDate = cohort.getStartDate();
        Instant internshipStart = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();

        // Calculate due dates with weekend roll-forward (§7.2)
        Instant laptopDue = rollForward(internshipStart.minus(7, ChronoUnit.DAYS));
        Instant emailDue = rollForward(internshipStart.minus(7, ChronoUnit.DAYS));
        Instant breezeCardDue = rollForward(internshipStart.minus(7, ChronoUnit.DAYS));
        Instant badgeDue = rollForward(internshipStart.minus(5, ChronoUnit.DAYS));

        Set<Task> setupTasks = Set.of(
            Task.builder()
                .caseEntity(caseEntity)
                .title("Request laptop")
                .description("IT_REQUEST_LAPTOP")
                .dueDate(laptopDue)
                .build(),
            Task.builder()
                .caseEntity(caseEntity)
                .title("Activate work email account")
                .description("IT_ACTIVATE_WORK_EMAIL")
                .dueDate(emailDue)
                .build(),
            Task.builder()
                .caseEntity(caseEntity)
                .title("Submit Breeze Card request")
                .description("IT_SUBMIT_BREEZE_CARD_REQUEST")
                .dueDate(breezeCardDue)
                .build(),
            Task.builder()
                .caseEntity(caseEntity)
                .title("Apply for building badge")
                .description("HR_APPLY_FOR_BADGE")
                .dueDate(badgeDue)
                .build()
        );

        caseEntity.getTasks().addAll(setupTasks);
        caseRepository.save(caseEntity);
    }

    /** Weekend roll-forward: if date falls on Sat/Sun, push to next Monday. */
    private Instant rollForward(Instant date) {
        LocalDate local = LocalDate.ofInstant(date, ZoneOffset.UTC);
        DayOfWeek dow = local.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY) local = local.plusDays(2);
        else if (dow == DayOfWeek.SUNDAY) local = local.plusDays(1);
        return local.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
