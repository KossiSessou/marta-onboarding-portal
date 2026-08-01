package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Document;
import com.marta.onboarding.domain.SignatureRequest;
import com.marta.onboarding.domain.OrientationChecklist;
import com.marta.onboarding.domain.Cohort;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.DocumentDirection;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.DocumentType;
import com.marta.onboarding.domain.enums.SignatureType;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.TaskStatus;
import com.marta.onboarding.dto.cases.CaseProgressResponse;
import com.marta.onboarding.dto.cases.CaseResponse;
import com.marta.onboarding.dto.cases.CreateCaseRequest;
import com.marta.onboarding.dto.cases.UpdateCaseRequest;
import com.marta.onboarding.dto.readiness.Blocker;
import com.marta.onboarding.dto.readiness.Readiness;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaseService {

    /** MARTA runs in Atlanta. Date arithmetic in UTC lands deadlines on the wrong day. */
    private static final ZoneId MARTA_ZONE = ZoneId.of("America/New_York");

    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final CohortRepository cohortRepository;
    private final TaskRepository taskRepository;
    private final DocumentRepository documentRepository;
    private final SignatureRequestRepository signatureRequestRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final ReadinessService readinessService;
    private final OnboardingDateSelectionRepository onboardingDateSelectionRepository;
    private final OrientationChecklistRepository orientationChecklistRepository;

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
    public Page<CaseResponse> listAll(Pageable pageable) {
        return caseRepository.findAllCases(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> listByStatus(CaseStatus status, Pageable pageable) {
        return caseRepository.findCasesByStatus(status, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> listTemplates(Pageable pageable) {
        return caseRepository.findByIsTemplateTrue(pageable)
            .map(this::toResponse);
    }

    /**
     * §3.1's wide view: phase, steps, owners, blockers, dates — and no PII.
     *
     * Separate from {@link #getById} on purpose. Collapsing the two is "the mistake that produces
     * either a useless queue or a PII leak".
     */
    @Transactional(readOnly = true)
    public CaseProgressResponse getProgress(UUID id) {
        Case c = caseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", id));

        var selection = onboardingDateSelectionRepository.findByCaseEntityId(id);
        Instant now = Instant.now();

        List<CaseProgressResponse.StepProgress> steps = taskRepository.findByCaseId(id).stream()
            .sorted(java.util.Comparator.comparing(
                Task::getDueDate, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
            .map(t -> CaseProgressResponse.StepProgress.builder()
                .id(t.getId())
                .code(t.getCode())
                .title(t.getTitle())
                .ownerRole(t.getOwnerRole())
                .status(t.getStatus())
                .blocking(t.isBlocking())
                .waived(t.isWaived())
                .dueDate(t.getDueDate())
                .overdue(!t.isSatisfied() && t.getDueDate() != null && t.getDueDate().isBefore(now))
                .notes(t.getNotes())
                .build())
            .toList();

        return CaseProgressResponse.builder()
            .id(c.getId())
            .caseNumber(c.getCaseNumber())
            .internName(c.getIntern().getName())
            .department(c.getDepartment())
            .status(c.getStatus())
            .internshipStartDate(c.getInternshipStartDate())
            .internshipEndDate(c.getInternshipEndDate())
            .pocName(c.getPocUser() != null ? c.getPocUser().getName() : null)
            .onboardingDate(selection.map(s -> s.getOption().getSessionDate()).orElse(null))
            .onboardingLocation(selection.map(s -> s.getOption().getLocation()).orElse(null))
            .readiness(readinessService.evaluate(c))
            .steps(steps)
            .build();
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

        // BR-02: one non-terminal case per intern. The partial unique index from V8 is the
        // race-safe backstop; this check exists so the common case gets a clear message
        // instead of a constraint violation.
        if (caseRepository.existsActiveCaseForIntern(intern.getId())) {
            throw new BusinessRuleException(
                "This intern already has an active onboarding case. Withdraw or complete it first.");
        }

        // Cohorts are deferred (§8), so this is optional now.
        Cohort cohort = request.getCohortId() == null ? null
            : cohortRepository.findById(request.getCohortId())
                .orElseThrow(() -> new ResourceNotFoundException("Cohort", "id", request.getCohortId()));

        User pocUser = request.getPocUserId() == null ? null
            : userRepository.findById(request.getPocUserId())
                .orElseThrow(() -> new ResourceNotFoundException("POC", "id", request.getPocUserId()));

        String caseNumber = generateCaseNumber();

        Case caseEntity = Case.builder()
            .caseNumber(caseNumber)
            .title(request.getTitle())
            .description(request.getDescription())
            .intern(intern)
            .cohort(cohort)
            .school(request.getSchool())
            .department(request.getDepartment())
            .internshipStartDate(request.getInternshipStartDate())
            .internshipEndDate(request.getInternshipEndDate())
            .pocUser(pocUser)
            .offerAcceptedAt(request.getOfferAcceptedAt())
            .build();

        Case saved = caseRepository.save(caseEntity);

        // BR-11: one audit row per state change.
        auditService.record("CASE_CREATE", "Case", saved.getId(), saved.getId(),
            "Recorded offer acceptance for " + intern.getName() + " (" + caseNumber + ")",
            Map.of(
                "internshipStartDate", String.valueOf(saved.getInternshipStartDate()),
                "department", String.valueOf(saved.getDepartment()),
                "pocUserId", String.valueOf(request.getPocUserId())));

        // BR-04: Create setup steps at case creation (§5.5)
        createSetupTasks(saved);

        // §1 Stage 2: the intern's own work. Without this a new case had nothing in it for them.
        createInternWork(saved, intern);

        notifyStage3(saved, intern);

        return toResponse(saved);
    }

    /**
     * Close the case — BR-07, BR-08 and BR-09, all previously unenforced.
     *
     * `CaseService.update` accepted {@code status = COMPLETE} from any HR caller with no checks
     * whatsoever, and {@code Action.CASE_COMPLETE} was declared but never consulted. Completion is
     * now its own operation with the gates the spec asks for.
     */
    @Transactional
    public CaseResponse complete(UUID id) {
        Case caseEntity = caseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", id));

        if (caseEntity.getStatus() == CaseStatus.COMPLETE) {
            return toResponse(caseEntity);
        }
        if (caseEntity.getStatus() == CaseStatus.WITHDRAWN) {
            throw new BusinessRuleException("A withdrawn case cannot be completed");
        }

        // BR-07: readiness, stated as named blockers rather than a bare refusal.
        Readiness readiness = readinessService.evaluate(caseEntity);
        if (!readiness.ready()) {
            String outstanding = readiness.blockers().stream()
                .limit(5)
                .map(Blocker::label)
                .collect(java.util.stream.Collectors.joining("; "));
            throw new BusinessRuleException("This case is not ready to close. Outstanding: " + outstanding);
        }

        // BR-08: the day-of steps must have been recorded at all.
        OrientationChecklist dayOf = orientationChecklistRepository.findByCaseEntityId(id)
            .orElseThrow(() -> new BusinessRuleException(
                "Day-of steps have not been recorded yet, so this case cannot be closed."));

        // BR-09: photo, badge, laptop and credentials, specifically.
        List<String> missing = new java.util.ArrayList<>();
        if (!dayOf.isPhotoTaken()) missing.add("photo");
        if (!dayOf.isBadgeIssued()) missing.add("badge");
        if (!dayOf.isLaptopIssued()) missing.add("laptop");
        if (!dayOf.isCredentialsProvisioned()) missing.add("credentials");
        if (!missing.isEmpty()) {
            throw new BusinessRuleException(
                "Day-of steps still outstanding: " + String.join(", ", missing));
        }

        caseEntity.setStatus(CaseStatus.COMPLETE);
        caseEntity.setCompletedAt(Instant.now());
        Case saved = caseRepository.save(caseEntity);

        auditService.record("CASE_COMPLETED", "Case", id, id,
            "Onboarding complete for " + saved.getIntern().getName()
                + " (" + saved.getCaseNumber() + ")");

        notifyOnboardingComplete(saved);

        return toResponse(saved);
    }

    /** §6 #9: ONBOARDING_COMPLETE to the intern, POC and HR. */
    private void notifyOnboardingComplete(Case saved) {
        String title = "Onboarding complete: " + saved.getIntern().getName();
        String body = saved.getIntern().getName() + " has completed onboarding ("
            + saved.getCaseNumber() + ").";
        String key = "ONBOARDING_COMPLETE:" + saved.getId();

        notificationService.enqueue(saved.getIntern().getId(),
            "Welcome to MARTA Technology", "You're all set — onboarding is complete.",
            NotificationCategory.ONBOARDING_COMPLETE, NotificationChannel.BOTH,
            "Case", saved.getId(), key + ":intern");

        if (saved.getPocUser() != null) {
            notificationService.enqueue(saved.getPocUser().getId(), title, body,
                NotificationCategory.ONBOARDING_COMPLETE, NotificationChannel.BOTH,
                "Case", saved.getId(), key + ":poc");
        }

        for (User hr : userRepository.findByRole(Role.HR)) {
            notificationService.enqueue(hr.getId(), title, body,
                NotificationCategory.ONBOARDING_COMPLETE, NotificationChannel.IN_APP,
                "Case", saved.getId(), key + ":hr:" + hr.getId());
        }
    }

    @Transactional
    public CaseResponse update(java.util.UUID id, UpdateCaseRequest request) {
        Case caseEntity = caseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", id));

        CaseStatus statusBefore = caseEntity.getStatus();

        if (request.getTitle() != null) caseEntity.setTitle(request.getTitle());
        if (request.getDescription() != null) caseEntity.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            // Completion has gates (BR-07/08/09), so it cannot be reached by a plain PATCH —
            // which is exactly how it used to work.
            if (request.getStatus() == CaseStatus.COMPLETE) {
                throw new BusinessRuleException(
                    "Use the complete action to close a case, so readiness and day-of steps are checked.");
            }
            caseEntity.setStatus(request.getStatus());
            if (request.getStatus() == CaseStatus.WITHDRAWN) {
                caseEntity.setCompletedAt(Instant.now());
            }
        }
        if (request.getSchool() != null) caseEntity.setSchool(request.getSchool());
        if (request.getDepartment() != null) caseEntity.setDepartment(request.getDepartment());
        if (request.getInternshipEndDate() != null) caseEntity.setInternshipEndDate(request.getInternshipEndDate());
        if (request.getPocUserId() != null) {
            caseEntity.setPocUser(userRepository.findById(request.getPocUserId())
                .orElseThrow(() -> new ResourceNotFoundException("POC", "id", request.getPocUserId())));
        }

        // §5.2 / §7.2: moving the anchor re-derives every deadline that hangs off it. Only the
        // still-open items shift — completed steps keep their historical due dates.
        if (request.getInternshipStartDate() != null
                && !request.getInternshipStartDate().equals(caseEntity.getInternshipStartDate())) {
            LocalDate before = caseEntity.getInternshipStartDate();
            caseEntity.setInternshipStartDate(request.getInternshipStartDate());
            recalculateOpenDeadlines(caseEntity);

            auditService.record("CASE_START_DATE_CHANGED", "Case", id, id,
                "Internship start date moved from " + before + " to " + request.getInternshipStartDate()
                    + "; open step deadlines re-derived",
                AuditService.change("internshipStartDate", before, request.getInternshipStartDate()));
        }

        if (request.getStatus() != null && request.getStatus() != statusBefore) {
            auditService.record("CASE_STATUS_CHANGED", "Case", id, id,
                "Case status " + statusBefore + " → " + request.getStatus(),
                AuditService.change("status", statusBefore, request.getStatus()));
        }

        return toResponse(caseRepository.save(caseEntity));
    }

    // delete() removed deliberately — see CaseController. BR-10 withdrawal is a status
    // transition, not a cascading hard delete.

    @Transactional(readOnly = true)
    public long countByStatus(CaseStatus status) {
        return caseRepository.countByStatus(status);
    }

    /**
     * §5.5 offsets, keyed by code, so a date change re-derives the same way creation did.
     */
    private static final java.util.Map<String, Integer> SETUP_OFFSET_DAYS = java.util.Map.of(
        "IT_REQUEST_LAPTOP", 7,
        "IT_ACTIVATE_WORK_EMAIL", 7,
        "IT_SUBMIT_BREEZE_CARD_REQUEST", 7,
        "HR_APPLY_FOR_BADGE", 5
    );

    /** §7.2: "recalculate open items when dates change." Closed items keep their history. */
    private void recalculateOpenDeadlines(Case caseEntity) {
        LocalDate start = caseEntity.getInternshipStartDate();
        for (Task task : caseEntity.getTasks()) {
            Integer offset = task.getCode() == null ? null : SETUP_OFFSET_DAYS.get(task.getCode());
            if (offset != null && !task.isSatisfied()) {
                task.setDueDate(deriveDueDate(start, offset));
            }
        }
    }

    private String generateCaseNumber() {
        return String.format("ONB-%d-%04d",
            java.time.Year.now(MARTA_ZONE).getValue(), caseRepository.nextCaseSequence());
    }

    private CaseResponse toResponse(Case c) {
        int totalTasks = (int) taskRepository.countByCaseId(c.getId());
        int completedTasks = (int) taskRepository.countByCaseIdAndStatus(c.getId(), com.marta.onboarding.domain.enums.TaskStatus.COMPLETED);
        // Live versions only, and "done" means APPROVED — BR-07 counts approvals, not uploads.
        int totalDocs = (int) documentRepository.countCurrentByCaseId(c.getId());
        int approvedDocs = (int) documentRepository.countCurrentByCaseIdAndStatus(
            c.getId(), com.marta.onboarding.domain.enums.DocumentStatus.APPROVED);
        int totalSigs = (int) signatureRequestRepository.countByCaseId(c.getId());
        int signedSigs = (int) signatureRequestRepository.countByCaseIdAndSignedTrue(c.getId());

        return CaseResponse.builder()
            .id(c.getId())
            .caseNumber(c.getCaseNumber())
            .title(c.getTitle())
            .description(c.getDescription())
            .status(c.getStatus())
            .internId(c.getIntern().getId())
            .internName(c.getIntern().getName())
            // Cohort is optional now (§8), so both of these can be absent.
            .cohortId(c.getCohort() != null ? c.getCohort().getId() : null)
            .cohortName(c.getCohort() != null ? c.getCohort().getName() : null)
            .isTemplate(c.isTemplate())
            .school(c.getSchool())
            .department(c.getDepartment())
            .internshipStartDate(c.getInternshipStartDate())
            .internshipEndDate(c.getInternshipEndDate())
            // §4 lists POC name and email as required on the intern's own screen.
            .pocUserId(c.getPocUser() != null ? c.getPocUser().getId() : null)
            .pocName(c.getPocUser() != null ? c.getPocUser().getName() : null)
            .pocEmail(c.getPocUser() != null ? c.getPocUser().getEmail() : null)
            .dueDate(c.getDueDate())
            .offerAcceptedAt(c.getOfferAcceptedAt())
            .completedAt(c.getCompletedAt())
            .createdAt(c.getCreatedAt())
            .totalTasks(totalTasks)
            .completedTasks(completedTasks)
            .totalDocuments(totalDocs)
            .approvedDocuments(approvedDocs)
            .totalSignatures(totalSigs)
            .signedSignatures(signedSigs)
            .readiness(readinessService.evaluate(c))
            .allDocumentsApproved(totalDocs > 0 && approvedDocs == totalDocs)
            .allTasksCompleted(totalTasks > 0 && completedTasks == totalTasks)
            .build();
    }

    /**
     * §1 Stage 2, step 6: "Document uploads and sign-offs. School documents, work authorization,
     * and the in-portal forms and acknowledgements."
     *
     * Nothing created any of this. Documents were only reachable through
     * {@code POST /api/cases/{id}/documents}, which has no UI, so every new case had zero documents
     * and zero acknowledgements — the intern's entire job was empty, the whole upload/review
     * pipeline was unreachable for a real case, and BR-07's "all required documents approved" was
     * vacuously true because there were none.
     *
     * Deliberately absent: {@code Form} rows. §1 Stage 2 says "in-portal forms" but never says
     * which, and §0 is explicit — "If neither covers it, ask — do not invent a business rule." The
     * form set is an open question for MARTA; readiness already counts whatever forms exist, so
     * seeding them later needs no code change here.
     */
    private void createInternWork(Case saved, User intern) {
        // The five named in §1 Stage 2 and seeded as templates in V2. All inbound: the intern
        // provides them.
        record RequiredDoc(DocumentType type, String label) {}
        List<RequiredDoc> required = List.of(
            new RequiredDoc(DocumentType.ENROLLMENT_VERIFICATION, "Enrollment verification"),
            new RequiredDoc(DocumentType.UNIVERSITY_INTERNSHIP_AGREEMENT, "University internship agreement"),
            new RequiredDoc(DocumentType.UNOFFICIAL_TRANSCRIPT, "Unofficial transcript"),
            new RequiredDoc(DocumentType.WORK_AUTHORIZATION, "Work authorization"),
            new RequiredDoc(DocumentType.LEARNING_OBJECTIVES, "Learning objectives")
        );

        for (RequiredDoc d : required) {
            documentRepository.save(Document.builder()
                .caseEntity(saved)
                .type(d.type())
                .label(d.label())
                .direction(DocumentDirection.INBOUND)
                .required(true)
                .status(DocumentStatus.PENDING_UPLOAD)
                .build());
        }

        // §8: "The acknowledgements the intern signs in Stage 2 are in scope." These four are the
        // ones the codebase already enumerates, which is the only evidence of intent available —
        // the separate HR-captured signature ceremony stays deferred.
        for (SignatureType type : SignatureType.values()) {
            signatureRequestRepository.save(SignatureRequest.builder()
                .caseEntity(saved)
                .signatureType(type)
                .signerName(intern.getName())
                .build());
        }

        auditService.record("CASE_WORK_SEEDED", "Case", saved.getId(), saved.getId(),
            "Created " + required.size() + " required documents and "
                + SignatureType.values().length + " acknowledgements",
            Map.of("documents", String.valueOf(required.size()),
                   "acknowledgements", String.valueOf(SignatureType.values().length)));
    }

    /**
     * §1 Stage 3: the setup work that acceptance kicks off, in parallel with the intern's own
     * tasks. Two emails, both required by §6 and both previously wrong:
     *
     *  - #2 SERVICE_DESK_SETUP_REQUESTED went to the *intern*, telling them to "complete the IT
     *    setup steps" — work only Service Desk can do. It is one digest to the Service Desk
     *    team, listing all three items.
     *  - #3 HR_BADGE_APPLICATION_REQUESTED was never sent at all.
     *
     * ACCOUNT_ACTIVATION is deliberately absent: §8 cuts the second email at acceptance ("One
     * activation email"), and the real one — with a working link — is issued by UserService when
     * the intern is invited. The version here carried no link at all.
     */
    private void notifyStage3(Case saved, User intern) {
        String who = intern.getName() + " (" + saved.getCaseNumber() + ")";
        String startsOn = ", starting " + saved.getInternshipStartDate();

        List<User> serviceDesk = userRepository.findByRole(Role.SERVICE_DESK);
        String setupBody = """
            Setup requested for %s%s. Three steps are now in your queue:
              • Request laptop
              • Activate work email account
              • Submit Breeze Card request
            Mark each complete in the portal once done so everyone can see the status."""
            .formatted(who, startsOn);

        for (User sd : serviceDesk) {
            notificationService.enqueue(sd.getId(),
                "Setup requested: " + who, setupBody,
                NotificationCategory.SERVICE_DESK_SETUP_REQUESTED, NotificationChannel.BOTH,
                "Case", saved.getId(),
                dedupe(NotificationCategory.SERVICE_DESK_SETUP_REQUESTED, saved, sd));
        }
        if (serviceDesk.isEmpty()) {
            log.warn("No SERVICE_DESK users exist — setup request for case {} notified nobody",
                saved.getCaseNumber());
        }

        for (User hr : userRepository.findByRole(Role.HR)) {
            notificationService.enqueue(hr.getId(),
                "Badge application needed: " + who,
                "Apply for a building badge for " + who + startsOn + ".",
                NotificationCategory.HR_BADGE_APPLICATION_REQUESTED, NotificationChannel.BOTH,
                "Case", saved.getId(),
                dedupe(NotificationCategory.HR_BADGE_APPLICATION_REQUESTED, saved, hr));
        }
    }

    /** One notification per (category, case, recipient) however many times creation is retried. */
    private String dedupe(NotificationCategory category, Case saved, User recipient) {
        return category.name() + ":" + saved.getId() + ":" + recipient.getId();
    }

    /**
     * BR-04: Setup steps are created and notified at case creation, not gated on document
     * approval. §5.5 names four, each with an owner and an offset from the internship start.
     *
     * The owner is the point: without it Service Desk cannot filter a queue and TASK_UPDATE
     * denies them every write. The code is the identity — never match these on title.
     */
    private void createSetupTasks(Case caseEntity) {
        LocalDate start = caseEntity.getInternshipStartDate();

        Set<Task> setupTasks = Set.of(
            setupTask(caseEntity, "IT_REQUEST_LAPTOP", "Request laptop", Role.SERVICE_DESK, start, 7),
            setupTask(caseEntity, "IT_ACTIVATE_WORK_EMAIL", "Activate work email account", Role.SERVICE_DESK, start, 7),
            setupTask(caseEntity, "IT_SUBMIT_BREEZE_CARD_REQUEST", "Submit Breeze Card request", Role.SERVICE_DESK, start, 7),
            setupTask(caseEntity, "HR_APPLY_FOR_BADGE", "Apply for building badge", Role.HR, start, 5)
        );

        caseEntity.getTasks().addAll(setupTasks);
        caseRepository.save(caseEntity);
    }

    private Task setupTask(Case caseEntity, String code, String title, Role owner,
                           LocalDate internshipStart, int daysBefore) {
        return Task.builder()
            .caseEntity(caseEntity)
            .code(code)
            .title(title)
            .ownerRole(owner)
            .dueDate(deriveDueDate(internshipStart, daysBefore))
            .build();
    }

    /**
     * §7.2 deadline math: offset back from the internship start, roll weekends forward, then
     * clamp to today+2 so a case created close to (or after) the start date does not land
     * with instantly-overdue steps.
     *
     * All arithmetic happens in MARTA's local zone. Doing it in UTC — as this previously did
     * — puts "7 days before start" at 8pm the prior evening in Atlanta and evaluates the
     * weekend roll against the wrong weekday.
     */
    private Instant deriveDueDate(LocalDate internshipStart, int daysBefore) {
        LocalDate due = rollForward(internshipStart.minusDays(daysBefore));

        LocalDate floor = rollForward(LocalDate.now(MARTA_ZONE).plusDays(2));
        if (due.isBefore(floor)) {
            due = floor;
        }
        return endOfDay(due);
    }

    /** Weekend roll-forward: Sat/Sun push to the following Monday. */
    private LocalDate rollForward(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY) return date.plusDays(2);
        if (dow == DayOfWeek.SUNDAY) return date.plusDays(1);
        return date;
    }

    /** Deadlines land at end of business day local time, not UTC midnight. */
    private Instant endOfDay(LocalDate date) {
        return date.atTime(LocalTime.of(17, 0)).atZone(MARTA_ZONE).toInstant();
    }
}
