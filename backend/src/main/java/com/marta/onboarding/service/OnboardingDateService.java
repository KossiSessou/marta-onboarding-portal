package com.marta.onboarding.service;

import com.marta.onboarding.domain.*;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.dto.onboardingdate.*;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OnboardingDateService {

    private final OnboardingDateOptionRepository optionRepository;
    private final OnboardingDateSelectionRepository selectionRepository;
    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    /** HR: list all active options (published or not). */
    @Transactional(readOnly = true)
    public List<OnboardingDateOptionResponse> listAllOptions() {
        return optionRepository.findByIsActiveTrueOrderBySessionDateAscStartTimeAsc()
            .stream().map(this::toOptionResponse).toList();
    }

    /** Intern: list only published options with available capacity. */
    @Transactional(readOnly = true)
    public List<OnboardingDateOptionResponse> listPublishedOptions() {
        return optionRepository.findByIsPublishedTrueAndIsActiveTrueOrderBySessionDateAscStartTimeAsc()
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

    /** Intern: select an onboarding date. BR-05: capacity enforced in-transaction. */
    @Transactional
    public OnboardingDateSelectionResponse selectDate(UUID caseId, UUID optionId, UUID userId) {
        OnboardingDateOption option = optionRepository.findById(optionId)
            .orElseThrow(() -> new ResourceNotFoundException("OnboardingDateOption", "id", optionId));

        if (!option.isPublished()) {
            throw new BusinessRuleException("This date option is not currently available");
        }

        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Check capacity (BR-05): count current selections + 1 <= capacity
        long currentCount = selectionRepository.countByOptionId(optionId);
        if (currentCount >= option.getCapacity()) {
            throw new BusinessRuleException("This date option is full. Please choose another date.");
        }

        // Check if case already has a selection — update it
        var existing = selectionRepository.findByCaseEntityId(caseId);
        if (existing.isPresent()) {
            OnboardingDateSelection selection = existing.get();
            selection.setOption(option);
            selection.setSelectedAt(Instant.now());
            selection.setSelectedBy(user);
            return toSelectionResponse(selectionRepository.save(selection));
        }

        // Create new selection
        OnboardingDateSelection selection = OnboardingDateSelection.builder()
            .caseEntity(caseEntity)
            .option(option)
            .selectedBy(user)
            .build();
        OnboardingDateSelection saved = selectionRepository.save(selection);

        // §6: ONBOARDING_DATE_CONFIRMED
        String dateStr = option.getSessionDate() != null ?
            option.getSessionDate().atStartOfDay(ZoneId.of("America/New_York"))
                .format(DateTimeFormatter.ofPattern("MMMM d, yyyy")) : "";
        notificationService.sendNotification(
            userId,
            "Onboarding date confirmed",
            "You've selected " + dateStr + " (" + option.getStartTime() + " - " + option.getEndTime() + ") at " + option.getLocation() + ".",
            NotificationCategory.ONBOARDING_DATE_CONFIRMED,
            NotificationChannel.BOTH,
            "Case",
            caseId
        );

        return toSelectionResponse(saved);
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
