package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Document;
import com.marta.onboarding.domain.Form;
import com.marta.onboarding.domain.SignatureRequest;
import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.dto.readiness.Blocker;
import com.marta.onboarding.dto.readiness.Blocker.BlockerKind;
import com.marta.onboarding.dto.readiness.Readiness;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * BR-07 in one place.
 *
 * "Readiness requires: all blocking steps complete or waived, all required documents approved,
 * required forms submitted, required videos complete, and an onboarding date selected."
 *
 * None of the five was checked together anywhere before. `CaseResponse` carried
 * `allDocumentsReceived` / `allTasksCompleted` booleans, and the three screens each computed their
 * own percentage — the intern's hero counted Service Desk's steps against the intern's progress.
 */
@Service
@RequiredArgsConstructor
public class ReadinessService {

    private static final ZoneId MARTA_ZONE = ZoneId.of("America/New_York");

    private final CaseRepository caseRepository;
    private final TaskRepository taskRepository;
    private final DocumentRepository documentRepository;
    private final FormRepository formRepository;
    private final SignatureRequestRepository signatureRequestRepository;
    private final VideoProgressService videoProgressService;
    private final OnboardingDateSelectionRepository selectionRepository;

    @Transactional(readOnly = true)
    public Readiness evaluate(UUID caseId) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));
        return evaluate(caseEntity);
    }

    @Transactional(readOnly = true)
    public Readiness evaluate(Case caseEntity) {
        List<Blocker> blockers = new ArrayList<>();
        int total = 0;
        int done = 0;

        // 1. Blocking steps: complete OR waived (BR-07's "or waived" is why Task.waived exists).
        for (Task task : taskRepository.findByCaseId(caseEntity.getId())) {
            if (!task.isBlocking()) continue;
            total++;
            if (task.isSatisfied()) {
                done++;
            } else {
                blockers.add(stepBlocker(task));
            }
        }

        // 2. Required documents must be APPROVED, not merely uploaded.
        for (Document doc : documentRepository.findByCaseIdAndRequiredTrue(caseEntity.getId())) {
            if (!doc.isCurrent()) continue;
            total++;
            if (doc.getStatus() == DocumentStatus.APPROVED) {
                done++;
            } else {
                blockers.add(new Blocker(
                    "DOCUMENT:" + doc.getType(),
                    documentLabel(doc),
                    BlockerKind.DOCUMENT,
                    // Waiting on HR once submitted; on the intern until then.
                    doc.getStatus() == DocumentStatus.UNDER_REVIEW ? Role.HR : Role.INTERN,
                    null, false));
            }
        }

        // 3. Forms.
        for (Form form : formRepository.findByCaseId(caseEntity.getId())) {
            total++;
            if (form.isCompleted()) {
                done++;
            } else {
                blockers.add(new Blocker(
                    "FORM:" + form.getFormType(),
                    form.getTitle() + " not submitted",
                    BlockerKind.FORM, Role.INTERN, null, false));
            }
        }

        // 4. Signatures the intern owes.
        for (SignatureRequest sig : signatureRequestRepository.findByCaseId(caseEntity.getId())) {
            total++;
            if (sig.isSigned()) {
                done++;
            } else {
                blockers.add(new Blocker(
                    "SIGNATURE:" + sig.getSignatureType(),
                    prettify(sig.getSignatureType().name()) + " not signed",
                    BlockerKind.SIGNATURE, Role.INTERN, null, false));
            }
        }

        // 5. Required videos (BR-06).
        List<String> outstandingVideos = videoProgressService.outstandingRequiredTitles(caseEntity.getId());
        long requiredVideoCount = outstandingVideos.size();
        total += requiredVideoCount;
        for (String title : outstandingVideos) {
            blockers.add(new Blocker(
                "VIDEO:" + title, title + " not confirmed watched",
                BlockerKind.VIDEO, Role.INTERN, null, false));
        }
        // Completed required videos also count toward the total.
        long completedRequired = countCompletedRequiredVideos(caseEntity.getId());
        total += completedRequired;
        done += completedRequired;

        // 6. An onboarding date must be chosen.
        total++;
        if (selectionRepository.findByCaseEntityId(caseEntity.getId()).isPresent()) {
            done++;
        } else {
            blockers.add(new Blocker(
                "ONBOARDING_DATE", "Onboarding date not selected",
                BlockerKind.ONBOARDING_DATE, Role.INTERN, null, false));
        }

        int percent = total == 0 ? 100 : (int) Math.round((done * 100.0) / total);

        return blockers.isEmpty()
            ? Readiness.readyNow(percent)
            : new Readiness(false, percent, sortByUrgency(blockers));
    }

    private Blocker stepBlocker(Task task) {
        LocalDate due = task.getDueDate() == null ? null
            : task.getDueDate().atZone(MARTA_ZONE).toLocalDate();
        boolean overdue = task.getDueDate() != null && task.getDueDate().isBefore(Instant.now());

        return new Blocker(
            task.getCode() != null ? "STEP:" + task.getCode() : "STEP:" + task.getId(),
            task.getTitle(),
            BlockerKind.SETUP_STEP,
            task.getOwnerRole(),
            due,
            overdue);
    }

    private String documentLabel(Document doc) {
        return switch (doc.getStatus()) {
            case PENDING_UPLOAD -> doc.getLabel() + " not submitted";
            case UNDER_REVIEW -> doc.getLabel() + " awaiting HR review";
            case REJECTED -> doc.getLabel() + " was not accepted — needs re-upload";
            case CORRECTION_REQUESTED -> doc.getLabel() + " needs a correction";
            case APPROVED -> doc.getLabel();
        };
    }

    private long countCompletedRequiredVideos(UUID caseId) {
        return videoProgressService.listWithProgress(caseId).stream()
            .filter(v -> v.isRequired() && v.isWatched())
            .count();
    }

    /** Overdue first, then soonest due, then everything undated — most urgent reads first. */
    private List<Blocker> sortByUrgency(List<Blocker> blockers) {
        return blockers.stream()
            .sorted((a, b) -> {
                if (a.overdue() != b.overdue()) return a.overdue() ? -1 : 1;
                if (a.dueDate() == null && b.dueDate() == null) return 0;
                if (a.dueDate() == null) return 1;
                if (b.dueDate() == null) return -1;
                return a.dueDate().compareTo(b.dueDate());
            })
            .toList();
    }

    private String prettify(String enumName) {
        String lower = enumName.toLowerCase().replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
