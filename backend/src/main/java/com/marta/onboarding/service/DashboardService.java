package com.marta.onboarding.service;

import com.marta.onboarding.dto.dashboard.*;
import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.policy.Policy;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final CaseRepository caseRepository;
    private final TaskRepository taskRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final OrientationChecklistRepository orientationRepository;

    @Transactional(readOnly = true)
    public InternDashboard getInternDashboard(UUID internId) {
        var tasks = taskRepository.findUpcomingTasks(
            java.time.Instant.now(),
            java.time.Instant.now().plusSeconds(7 * 86400L)
        );

        var cases = caseRepository.findByInternIdAndIsTemplateFalse(internId,
            org.springframework.data.domain.PageRequest.of(0, 100));

        List<InternDashboard.TaskSummary> taskSummaries = tasks.stream()
            .limit(5)
            .map(t -> InternDashboard.TaskSummary.builder()
                .title(t.getTitle())
                .dueDate(t.getDueDate() != null ? t.getDueDate().toString() : "No due date")
                .status(t.getStatus().name())
                .build())
            .toList();

        return InternDashboard.builder()
            .welcomeMessage("Welcome back!")
            .upcomingTasks(taskSummaries)
            .unreadNotifications((int) notificationRepository.countByRecipientIdAndReadFalse(internId))
            .build();
    }

    @Transactional(readOnly = true)
    public HrDashboard getHrDashboard() {
        long activeCases = caseRepository.countByStatus(CaseStatus.OFFER_ACCEPTED) +
                           caseRepository.countByStatus(CaseStatus.DOCUMENTS) +
                           caseRepository.countByStatus(CaseStatus.TECH_PREP) +
                           caseRepository.countByStatus(CaseStatus.ORIENTATION_SCHEDULED) +
                           caseRepository.countByStatus(CaseStatus.ORIENTATION_COMPLETE);

        return HrDashboard.builder()
            .activeCases((int) activeCases)
            .build();
    }

    @Transactional(readOnly = true)
    public PocDashboard getPocDashboard(UUID pocId) {
        var assignedCases = caseRepository.findAssignedCases(pocId,
            org.springframework.data.domain.PageRequest.of(0, 100));

        return PocDashboard.builder()
            .activeCases(assignedCases.getTotalElements() > 0 ? (int) assignedCases.getTotalElements() : 0)
            .build();
    }

    @Transactional(readOnly = true)
    public ServiceDeskDashboard getServiceDeskDashboard() {
        long open = caseRepository.countByStatus(CaseStatus.OFFER_ACCEPTED);
        long inProgress = caseRepository.countByStatus(CaseStatus.DOCUMENTS)
                        + caseRepository.countByStatus(CaseStatus.TECH_PREP);

        return ServiceDeskDashboard.builder()
            .openCases((int) open)
            .inProgressCases((int) inProgress)
            .totalCases(caseRepository.count())
            .build();
    }

    @Transactional(readOnly = true)
    public AdminDashboard getAdminDashboard() {
        return AdminDashboard.builder()
            .totalUsers((int) userRepository.count())
            .totalInterns(userRepository.findByRole(com.marta.onboarding.domain.enums.Role.INTERN).size())
            .totalCases((int) caseRepository.count())
            .build();
    }
}
