package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Form;
import com.marta.onboarding.dto.form.CreateFormRequest;
import com.marta.onboarding.dto.form.FormResponse;
import com.marta.onboarding.dto.form.UpdateFormRequest;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.FormRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FormService {

    private final FormRepository formRepository;
    private final CaseRepository caseRepository;

    @Transactional(readOnly = true)
    public List<FormResponse> listByCase(UUID caseId) {
        return formRepository.findByCaseId(caseId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public FormResponse getById(UUID id) {
        Form form = formRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Form", "id", id));
        return toResponse(form);
    }

    @Transactional
    public FormResponse create(UUID caseId, CreateFormRequest request) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        Form form = Form.builder()
            .caseEntity(caseEntity)
            .formType(request.getFormType())
            .title(request.getTitle())
            .data(request.getData())
            .build();

        return toResponse(formRepository.save(form));
    }

    @Transactional
    public FormResponse update(UUID id, UpdateFormRequest request) {
        Form form = formRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Form", "id", id));

        if (request.getData() != null) form.setData(request.getData());
        if (request.getCompleted() != null) form.setCompleted(request.getCompleted());

        return toResponse(formRepository.save(form));
    }

    @Transactional
    public void delete(UUID id) {
        if (!formRepository.existsById(id)) {
            throw new ResourceNotFoundException("Form", "id", id);
        }
        formRepository.deleteById(id);
    }

    private FormResponse toResponse(Form f) {
        return FormResponse.builder()
            .id(f.getId())
            .caseId(f.getCaseEntity().getId())
            .formType(f.getFormType())
            .title(f.getTitle())
            .data(f.getData())
            .completed(f.isCompleted())
            .createdAt(f.getCreatedAt())
            .build();
    }
}
