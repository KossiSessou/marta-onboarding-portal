package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Document;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.dto.document.CreateDocumentRequest;
import com.marta.onboarding.dto.document.DocumentResponse;
import com.marta.onboarding.dto.document.ReviewDocumentRequest;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.DocumentRepository;
import com.marta.onboarding.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Value("${app.max-upload-bytes:10485760}")
    private long maxUploadBytes;

    @Transactional(readOnly = true)
    public List<DocumentResponse> listByCase(UUID caseId) {
        return documentRepository.findByCaseId(caseId).stream()
            .filter(Document::isCurrent)
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listRequiredByCase(UUID caseId) {
        return documentRepository.findByCaseIdAndRequiredTrue(caseId).stream()
            .filter(Document::isCurrent)
            .map(this::toResponse)
            .toList();
    }

    /** §4: HR's document review queue. Everything waiting on a decision, oldest first. */
    @Transactional(readOnly = true)
    public List<DocumentResponse> listAwaitingReview() {
        return documentRepository.findByStatusAndCurrentTrueOrderByCreatedAtAsc(
                DocumentStatus.UNDER_REVIEW).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getById(UUID id) {
        return toResponse(load(id));
    }

    @Transactional
    public DocumentResponse create(UUID caseId, CreateDocumentRequest request) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        Document doc = Document.builder()
            .caseEntity(caseEntity)
            .type(request.getType())
            .label(request.getLabel())
            .direction(request.getDirection())
            .required(request.isRequired())
            .status(DocumentStatus.PENDING_UPLOAD)
            .build();

        return toResponse(documentRepository.save(doc));
    }

    /**
     * Store an uploaded file against a document slot.
     *
     * Resubmission inserts a new row at {@code version + 1} and demotes the previous one, so the
     * correction cycle in §7 keeps its history. The old implementation overwrote
     * {@code storage_key} in place, orphaning the previous blob and destroying the trail.
     */
    @Transactional
    public DocumentResponse upload(UUID id, MultipartFile file) {
        Document current = load(id);

        if (current.getStatus() == DocumentStatus.APPROVED) {
            throw new BusinessRuleException(
                "This document has already been approved. Ask HR to reopen it before replacing it.");
        }

        UploadedFile validated = UploadedFile.validate(file, maxUploadBytes);
        String key = storageService.generateKey("documents", validated.safeFilename());
        storageService.upload(key, validated.content(), validated.sniffedContentType());

        Document target = current;

        // First upload fills the slot; a later one supersedes it as a new version.
        if (current.getStorageKey() != null) {
            current.setCurrent(false);
            documentRepository.save(current);

            target = Document.builder()
                .caseEntity(current.getCaseEntity())
                .type(current.getType())
                .label(current.getLabel())
                .direction(current.getDirection())
                .required(current.isRequired())
                .version(current.getVersion() + 1)
                .current(true)
                .build();
        }

        target.setStorageKey(key);
        // Sniffed, not the client's declared header.
        target.setMimeType(validated.sniffedContentType());
        target.setFileSize((long) validated.content().length);
        target.setSha256(validated.sha256());
        target.setOriginalFilename(validated.safeFilename());
        target.setStatus(DocumentStatus.UNDER_REVIEW);
        // A resubmission is a fresh decision; clear the previous verdict.
        target.setReviewComment(null);
        target.setReviewedBy(null);
        target.setReviewedAt(null);
        target.setReceived(true);
        target.setApproved(false);

        Document saved = documentRepository.save(target);

        auditService.record("DOCUMENT_UPLOADED", "Document", saved.getId(),
            saved.getCaseEntity().getId(),
            saved.getLabel() + " uploaded (v" + saved.getVersion() + ")",
            Map.of("sha256", validated.sha256(),
                   "contentType", validated.sniffedContentType(),
                   "bytes", String.valueOf(validated.content().length)));

        return toResponse(saved);
    }

    /**
     * Retrieve bytes for download, recording who looked.
     *
     * The access trail goes to audit_log rather than the pre-existing document_downloads table:
     * that table models a user fetching a blank *template*, not access to an intern's uploaded
     * PII, and nothing ever wrote to it. audit_log is append-only at the database, which is the
     * stronger guarantee for a record of who read what.
     */
    @Transactional
    public DownloadPayload download(UUID id, UUID actorUserId) {
        Document doc = load(id);
        if (doc.getStorageKey() == null) {
            throw new ResourceNotFoundException("Document", "id", id);
        }

        auditService.record("DOCUMENT_DOWNLOADED", "Document", doc.getId(),
            doc.getCaseEntity().getId(),
            "Downloaded " + doc.getLabel() + " (v" + doc.getVersion() + ")",
            Map.of("sha256", String.valueOf(doc.getSha256())));

        return new DownloadPayload(
            storageService.download(doc.getStorageKey()),
            doc.getMimeType(),
            doc.getOriginalFilename() != null ? doc.getOriginalFilename() : "document",
            doc.getFileSize());
    }

    public record DownloadPayload(java.io.InputStream stream, String contentType,
                                  String filename, Long size) {}

    /**
     * HR's verdict. §7: "mandatory comment on reject/correction" — enforced here and again by a
     * CHECK constraint, so no path can skip it.
     *
     * Fires §6 #5 DOCUMENT_APPROVED or #4 DOCUMENT_ACTION_REQUIRED. Neither was ever sent: the
     * service did not even inject NotificationService, so an intern was never told a document
     * had been rejected.
     */
    @Transactional
    public DocumentResponse review(UUID id, ReviewDocumentRequest request) {
        Document doc = load(id);
        DocumentStatus target = request.getStatus();

        if (doc.getStatus() == DocumentStatus.PENDING_UPLOAD) {
            throw new BusinessRuleException("Nothing has been uploaded for this document yet");
        }
        if (target != DocumentStatus.APPROVED
                && target != DocumentStatus.REJECTED
                && target != DocumentStatus.CORRECTION_REQUESTED) {
            throw new BusinessRuleException("A review must approve, reject, or request a correction");
        }

        boolean needsComment = target == DocumentStatus.REJECTED
            || target == DocumentStatus.CORRECTION_REQUESTED;
        if (needsComment && (request.getComment() == null || request.getComment().isBlank())) {
            throw new BusinessRuleException(
                "Explain what the intern needs to fix — a comment is required to reject or request a correction");
        }

        User reviewer = userRepository.findById(request.getReviewerUserId())
            .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getReviewerUserId()));

        DocumentStatus before = doc.getStatus();
        doc.setStatus(target);
        doc.setReviewComment(request.getComment());
        doc.setReviewedBy(reviewer);
        doc.setReviewedAt(Instant.now());
        doc.setApproved(target == DocumentStatus.APPROVED);

        Document saved = documentRepository.save(doc);
        UUID caseId = saved.getCaseEntity().getId();
        User intern = saved.getCaseEntity().getIntern();

        if (target == DocumentStatus.APPROVED) {
            notificationService.enqueue(intern.getId(),
                saved.getLabel() + " approved",
                "Your " + saved.getLabel() + " has been approved. Nothing further needed.",
                NotificationCategory.DOCUMENT_APPROVED, NotificationChannel.BOTH,
                "Document", saved.getId(),
                "DOCUMENT_APPROVED:" + saved.getId());
        } else {
            String verb = target == DocumentStatus.REJECTED ? "was not accepted" : "needs a correction";
            notificationService.enqueue(intern.getId(),
                "Action needed: " + saved.getLabel(),
                "Your " + saved.getLabel() + " " + verb + ".\n\n" + request.getComment()
                    + "\n\nUpload a replacement in the portal.",
                NotificationCategory.DOCUMENT_ACTION_REQUIRED, NotificationChannel.BOTH,
                "Document", saved.getId(),
                "DOCUMENT_ACTION_REQUIRED:" + saved.getId() + ":" + saved.getVersion());
        }

        auditService.record("DOCUMENT_REVIEWED", "Document", saved.getId(), caseId,
            saved.getLabel() + ": " + before + " → " + target,
            AuditService.change("status", before, target));

        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Document doc = load(id);
        auditService.record("DOCUMENT_DELETED", "Document", id, doc.getCaseEntity().getId(),
            "Deleted " + doc.getLabel() + " (v" + doc.getVersion() + ")");
        documentRepository.delete(doc);
    }

    private Document load(UUID id) {
        return documentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Document", "id", id));
    }

    private DocumentResponse toResponse(Document d) {
        return DocumentResponse.builder()
            .id(d.getId())
            .caseId(d.getCaseEntity().getId())
            .internName(d.getCaseEntity().getIntern() != null
                ? d.getCaseEntity().getIntern().getName() : null)
            .caseNumber(d.getCaseEntity().getCaseNumber())
            .type(d.getType())
            .label(d.getLabel())
            .direction(d.getDirection())
            .status(d.getStatus())
            .version(d.getVersion())
            // Never expose the storage key: §7 forbids direct storage URLs. Downloads go
            // through the authorized endpoint.
            .hasFile(d.getStorageKey() != null)
            .mimeType(d.getMimeType())
            .fileSize(d.getFileSize())
            .originalFilename(d.getOriginalFilename())
            .required(d.isRequired())
            .reviewComment(d.getReviewComment())
            .reviewedByName(d.getReviewedBy() != null ? d.getReviewedBy().getName() : null)
            .reviewedAt(d.getReviewedAt())
            .notes(d.getNotes())
            .createdAt(d.getCreatedAt())
            .build();
    }
}
