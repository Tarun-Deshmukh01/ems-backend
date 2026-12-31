package com.ems.backend.designation;

import java.util.List;

import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.exception.ConflictException;
import com.ems.backend.common.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DesignationService {

    private final DesignationRepository designationRepository;

    public DesignationService(DesignationRepository designationRepository) {
        this.designationRepository = designationRepository;
    }

    @Transactional
    public DesignationResponse create(DesignationRequest request) {
        String name = request.name().trim();
        if (designationRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A designation with this name already exists.");
        }
        return DesignationResponse.from(designationRepository.save(
                new Designation(name, clean(request.description()))));
    }

    @Transactional(readOnly = true)
    public List<DesignationResponse> findAll() {
        return designationRepository.findAllByOrderByNameAsc().stream()
                .map(DesignationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DesignationResponse findById(Long id) {
        return DesignationResponse.from(findDesignation(id));
    }

    @Transactional
    public DesignationResponse update(Long id, DesignationRequest request) {
        Designation designation = findDesignation(id);
        String name = request.name().trim();
        if (designationRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("A designation with this name already exists.");
        }
        designation.update(name, clean(request.description()));
        return DesignationResponse.from(designation);
    }

    @Transactional
    public DesignationResponse updateStatus(Long id, CatalogStatus status) {
        Designation designation = findDesignation(id);
        designation.setStatus(status);
        return DesignationResponse.from(designation);
    }

    private Designation findDesignation(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation details could not be found."));
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
