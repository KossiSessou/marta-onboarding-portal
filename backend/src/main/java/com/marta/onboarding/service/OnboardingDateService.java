package com.marta.onboarding.service;

import com.marta.onboarding.domain.*;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.dto.onboardingdate.*;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OnboardingDateService {

    private static final ZoneId MARTA_ZONE = ZoneId.of("America/New_York");

    private final OnboardingDateOptionRepository optionRepository;
    private final OnboardingDateSelectionRepository selectionRepository;
    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final OrientationService orientationService;

    /** HR: list all active options (published or not). */
    @Transactional(readOnly = true)
    public List<OnboardingDateOptionResponse> listAllOptions() {
        return optionRepository.findByIsActiveTrueOrderBySessionDateAscStartTimeAsc()
            .stream().map(this::toOptionResponse).toList();
    }

    /**
     * Intern: published, active, still in the future. Full options are returned but flagged, so
     * the picker can show them as unavailable rather than silently omitting a date the intern may
     * have been told about.
     */
    @Transactional(readOnly = true)
    public List<OnboardingDateOptionResponse> listPublishedOptions() {
        return optionRepository.findSelectableOptions(LocalDate.now(MARTA_ZONE))
            .stream().map(this::toOptionResponse).toList();
    }

    /** HR: create a new onboarding date option. */
    @Transactional
    public OnboardingDateOptionResponse createOption(CreateDateOptionRequest request) {
        OnboardingDateOption option = OnboardingDateOption.builder()
            .sessionDate(request.getSessionDate())
            .startTime(request.getStartTime())
            .endTime(request.getEndTime())
            .location(request.getLocation())
            .capacity(request.getCapacity() != null ? request.getCapacity() : 30)
            .build();
        return toOptionResponse(optionRepository.save(option));
    }

    /** HR: publish/unpublish an option. */
    @Transactional
    public OnboardingDateOptionResponse togglePublish(UUID optionId, boolean published) {
        OnboardingDateOption option = optionRepository.findById(optionId)
            .orElseThrow(() -> new ResourceNotFoundException("OnboardingDateOption", "id", optionId));
        option.setPublished(published);
        return toOptionResponse(optionRepository.save(option));
    }

    /**
     * Choose (or change) the onboarding date for a case.
     *
     * BR-05: capacity is enforced against a locked option row, so two interns racing for the last
     * slot cannot both succeed. §5.2 also allows HR to override or reassign a selection, which is
     * why this is not intern-only — the old implementation required {@code role == INTERN}, so HR
     * could not override at all even though §3 grants it.
     */
    @Transactional
    public OnboardingDateSelectionResponse selectDate(UUID caseId, UUID optionId, UUID userId) {
        // Locked read: everything below runs with this option serialised.
        OnboardingDateOption option = optionRepository.findByIdForUpdate(optionId)
            .orElseThrow(() -> new ResourceNotFoundException("OnboardingDateOption", "id", optionId));

        if (!option.isPublished() || !option.isActive()) {
            throw new BusinessRuleException("This date option is not currently available");
        }
        if (option.getSessionDate().isBefore(LocalDate.now(MARTA_ZONE))) {
            throw new BusinessRuleException("That onboarding date has already passed");
        }

        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        var existing = selectionRepository.findByCaseEntityId(caseId);
        UUID previousOptionId = existing.map(s -> s.getOption().getId()).orElse(null);

        // Re-confirming the same date is a no-op rather than a capacity failure: the old code
        // counted the case's own row, so the intern holding the last slot could not re-confirm.
        if (optionId.equals(previousOptionId)) {
            return toSelectionResponse(existing.get());
        }

        long taken = selectionRepository.countByOptionId(optionId);
        if (taken >= option.getCapacity()) {
            throw new BusinessRuleException("That date is now full. Please choose another.");
        }

        OnboardingDateSelection selection = existing.orElseGet(() ->
            OnboardingDateSelection.builder().caseEntity(caseEntity).build());
        selection.setOption(option);
        selection.setSelectedAt(Instant.now());
        selection.setSelectedBy(user);
        OnboardingDateSelection saved = selectionRepository.save(selection);

        boolean isOverride = previousOptionId != null;
        auditService.record(
            isOverride ? "ONBOARDING_DATE_CHANGED" : "ONBOARDING_DATE_SELECTED",
            "Case", caseId, caseId,
            (isOverride ? "Onboarding date changed to " : "Onboarding date selected: ")
                + option.getSessionDate() + " at " + option.getLocation(),
            Map.of("optionId", optionId.toString(),
                   "previousOptionId", String.valueOf(previousOptionId),
                   "selectedBy", user.getEmail()));

        // BR-08 needs a day-of checklist to exist before the case can close, and the chosen date
        // is the natural moment to create it. Nothing created these rows before.
        orientationService.ensureChecklistExists(caseEntity,
            option.getSessionDate().atTime(option.getStartTime()).atZone(MARTA_ZONE).toInstant());

        // Notify on every path, including a change. The old code returned early when updating an
        // existing selection, so changing a date told nobody.
        notifyDateConfirmed(caseEntity, option, isOverride);

        return toSelectionResponse(saved);
    }

    /** §6 #6: "Intern, cc POC and HR." Previously the intern only. */
    private void notifyDateConfirmed(Case caseEntity, OnboardingDateOption option, boolean changed) {
        String when = option.getSessionDate()
            .format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))
            + ", " + option.getStartTime() + "–" + option.getEndTime();
        String title = (changed ? "Onboarding date changed: " : "Onboarding date confirmed: ")
            + caseEntity.getIntern().getName();
        String body = caseEntity.getIntern().getName() + " is booked for " + when
            + " at " + option.getLocation() + ".";
        String bucket = option.getId() + ":" + (changed ? Instant.now().toEpochMilli() : "initial");

        notificationService.enqueue(caseEntity.getIntern().getId(), title, body,
            NotificationCategory.ONBOARDING_DATE_CONFIRMED, NotificationChannel.BOTH,
            "Case", caseEntity.getId(),
            "ONBOARDING_DATE_CONFIRMED:" + caseEntity.getId() + ":" + bucket);

        if (caseEntity.getPocUser() != null) {
            notificationService.enqueue(caseEntity.getPocUser().getId(), title, body,
                NotificationCategory.ONBOARDING_DATE_CONFIRMED, NotificationChannel.IN_APP,
                "Case", caseEntity.getId(),
                "ONBOARDING_DATE_CONFIRMED:poc:" + caseEntity.getId() + ":" + bucket);
        }

        for (User hr : userRepository.findByRole(Role.HR)) {
            notificationService.enqueue(hr.getId(), title, body,
                NotificationCategory.ONBOARDING_DATE_CONFIRMED, NotificationChannel.IN_APP,
                "Case", caseEntity.getId(),
                "ONBOARDING_DATE_CONFIRMED:hr:" + hr.getId() + ":" + caseEntity.getId() + ":" + bucket);
        }
    }

    /** Intern: get their current date selection. */
    @Transactional(readOnly = true)
    public OnboardingDateSelectionResponse getMySelection(UUID caseId) {
        return selectionRepository.findByCaseEntityId(caseId)
            .map(this::toSelectionResponse)
            .orElse(null);
    }

    private OnboardingDateOptionResponse toOptionResponse(OnboardingDateOption o) {
        long selectedCount = selectionRepository.countByOptionId(o.getId());
        return OnboardingDateOptionResponse.builder()
            .id(o.getId())
            .sessionDate(o.getSessionDate())
            .startTime(o.getStartTime())
            .endTime(o.getEndTime())
            .location(o.getLocation())
            .capacity(o.getCapacity())
            .selectedCount((int) selectedCount)
            .isPublished(o.isPublished())
            .createdAt(o.getCreatedAt())
            .build();
    }

    private OnboardingDateSelectionResponse toSelectionResponse(OnboardingDateSelection s) {
        return OnboardingDateSelectionResponse.builder()
            .id(s.getId())
            .caseId(s.getCaseEntity().getId())
            .optionId(s.getOption().getId())
            .sessionDate(s.getOption().getSessionDate())
            .startTime(s.getOption().getStartTime())
            .endTime(s.getOption().getEndTime())
            .location(s.getOption().getLocation())
            .selectedAt(s.getSelectedAt())
            .selectedByName(s.getSelectedBy().getName())
            .build();
    }
}
