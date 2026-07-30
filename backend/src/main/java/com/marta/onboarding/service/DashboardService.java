package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.NotificationStatus;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import com.marta.onboarding.dto.dashboard.*;
import com.marta.onboarding.dto.readiness.Readiness;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Role dashboards, populated.
 *
 * Previously every DTO declared rich fields that this service never set. Jackson is configured
 * `default-property-inclusion: non_null`, so those fields were omitted from the JSON — while
 * primitive ints survived as 0. The frontend discriminated on presence of the omitted fields, so
 * INTERN, HR and POC all fell through to "Dashboard unavailable", and SERVICE_DESK and ADMIN
 * rendered rows of zeros that were never computed.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    /** Bound on how many open cases we evaluate readiness for when building counters. */
    private static final int READINESS_SCAN_LIMIT = 200;

    private final CaseRepository caseRepository;
    private final TaskRepository taskRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final OnboardingDateSelectionRepository selectionRepository;
    private final ReadinessService readinessService;

    @Transactional(readOnly = true)
    public InternDashboard getInternDashboard(UUID internId) {
        Case activeCase = caseRepository
            .findByInternIdAndIsTemplateFalse(internId, PageRequest.of(0, 1))
            .stream().findFirst().orElse(null);

        InternDashboard.InternDashboardBuilder builder = InternDashboard.builder()
            .unreadNotifications((int) notificationRepository.countByRecipientIdAndReadFalse(internId));

        if (activeCase == null) {
            return builder.build();
        }

        return builder
            .internName(activeCase.getIntern().getName())
            .caseNumber(activeCase.getCaseNumber())
            .internshipStartDate(activeCase.getInternshipStartDate())
            .onboardingDate(selectionRepository.findByCaseEntityId(activeCase.getId())
                .map(s -> s.getOption().getSessionDate()).orElse(null))
            .readiness(readinessService.evaluate(activeCase))
            .build();
    }

    @Transactional(readOnly = true)
    public HrDashboard getHrDashboard() {
        List<Case> open = openCases();

        int ready = 0;
        List<HrDashboard.CaseSummary> recent = new java.util.ArrayList<>();

        for (Case c : open) {
            Readiness readiness = readinessService.evaluate(c);
            if (readiness.ready()) ready++;
            if (recent.size() < 10) {
                recent.add(HrDashboard.CaseSummary.builder()
                    .id(c.getId())
                    .caseNumber(c.getCaseNumber())
                    .internName(c.getIntern().getName())
                    .department(c.getDepartment())
                    .internshipStartDate(c.getInternshipStartDate())
                    .status(c.getStatus().name())
                    .outstandingBlockers(readiness.blockers().size())
                    .ready(readiness.ready())
                    .build());
            }
        }

        return HrDashboard.builder()
            .activeCases(open.size())
            .documentsAwaitingReview(documentRepository
                .findByStatusAndCurrentTrueOrderByCreatedAtAsc(DocumentStatus.UNDER_REVIEW).size())
            .overdueItems(taskRepository.findAllOverdue(Instant.now()).size())
            .readyForOrientation(ready)
            .recentCases(recent)
            .build();
    }

    @Transactional(readOnly = true)
    public ServiceDeskDashboard getServiceDeskDashboard() {
        Instant now = Instant.now();
        return ServiceDeskDashboard.builder()
            .openSteps(taskRepository.findUpcomingByOwnerRole(
                Role.SERVICE_DESK, now, now.plus(Duration.ofDays(365))).size())
            .overdueSteps(taskRepository.findOverdueByOwnerRole(Role.SERVICE_DESK, now).size())
            .dueThisWeek(taskRepository.findUpcomingByOwnerRole(
                Role.SERVICE_DESK, now, now.plus(Duration.ofDays(7))).size())
            .build();
    }

    @Transactional(readOnly = true)
    public PocDashboard getPocDashboard(UUID pocId) {
        List<Case> assigned = caseRepository
            .findAssignedCases(pocId, PageRequest.of(0, READINESS_SCAN_LIMIT))
            .getContent();

        int withBlockers = 0;
        List<PocDashboard.InternProgress> interns = new java.util.ArrayList<>();

        for (Case c : assigned) {
            Readiness readiness = readinessService.evaluate(c);
            if (!readiness.ready()) withBlockers++;
            interns.add(PocDashboard.InternProgress.builder()
                .caseId(c.getId())
                .name(c.getIntern().getName())
                .internshipStartDate(c.getInternshipStartDate())
                .onboardingDate(selectionRepository.findByCaseEntityId(c.getId())
                    .map(s -> s.getOption().getSessionDate()).orElse(null))
                .percentComplete(readiness.percentComplete())
                .outstandingBlockers(readiness.blockers().size())
                .ready(readiness.ready())
                .build());
        }

        return PocDashboard.builder()
            .assignedInterns(assigned.size())
            .internsWithBlockers(withBlockers)
            .interns(interns)
            .build();
    }

    @Transactional(readOnly = true)
    public AdminDashboard getAdminDashboard() {
        return AdminDashboard.builder()
            .totalUsers((int) userRepository.count())
            .totalInterns(userRepository.findByRole(Role.INTERN).size())
            .invitedUsers(userRepository.countByUserStatus(UserStatus.INVITED))
            .activeCases(openCases().size())
            .notificationsPending(notificationRepository.countByStatus(NotificationStatus.PENDING))
            .notificationsFailed(notificationRepository.countByStatus(NotificationStatus.FAILED))
            .build();
    }

    /**
     * Open cases, capped.
     *
     * Readiness is evaluated per case, so this is N queries for N cases. That is fine at MARTA's
     * scale (tens of interns per cohort) and the cap keeps it bounded, but it is the first thing to
     * replace with a projection if case volume ever grows.
     */
    private List<Case> openCases() {
        return caseRepository.findOpenCases(PageRequest.of(0, READINESS_SCAN_LIMIT)).getContent();
    }
}
