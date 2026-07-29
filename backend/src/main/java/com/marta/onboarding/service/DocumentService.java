package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Document;
import com.marta.onboarding.dto.document.CreateDocumentRequest;
import com.marta.onboarding.dto.document.DocumentResponse;
import com.marta.onboarding.dto.document.UpdateDocumentRequest;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final CaseRepository caseRepository;

    @Transactional(readOnly = true)
    public List<DocumentResponse> listByCase(UUID caseId) {
        return documentRepository.findByCaseId(caseId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listRequiredByCase(UUID caseId) {
        return documentRepository.findByCaseIdAndRequiredTrue(caseId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getById(UUID id) {
        Document doc = documentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Document", "id", id));
        return toResponse(doc);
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
            .build();

        return toResponse(documentRepository.save(doc));
    }

    @Transactional
    public DocumentResponse update(UUID id, UpdateDocumentRequest request) {
        Document doc = documentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Document", "id", id));

        if (request.getReceived() != null) doc.setReceived(request.getReceived());
        if (request.getApproved() != null) doc.setApproved(request.getApproved());
        if (request.getNotes() != null) doc.setNotes(request.getNotes());

        return toResponse(documentRepository.save(doc));
    }

    @Transactional
    public DocumentResponse upload(UUID id, String storageKey, String mimeType, Long fileSize) {
        Document doc = documentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Document", "id", id));

        doc.setStorageKey(storageKey);
        doc.setMimeType(mimeType);
        doc.setFileSize(fileSize);
        doc.setReceived(true);

        return toResponse(documentRepository.save(doc));
    }

    @Transactional
    public void delete(UUID id) {
        if (!documentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Document", "id", id);
        }
        documentRepository.deleteById(id);
    }

    private DocumentResponse toResponse(Document d) {
        return DocumentResponse.builder()
            .id(d.getId())
            .caseId(d.getCaseEntity().getId())
            .type(d.getType())
            .label(d.getLabel())
            .direction(d.getDirection())
            .storageKey(d.getStorageKey())
            .mimeType(d.getMimeType())
            .fileSize(d.getFileSize())
            .required(d.isRequired())
            .received(d.isReceived())
            .approved(d.isApproved())
            .notes(d.getNotes())
            .createdAt(d.getCreatedAt())
            .build();
    }
}
