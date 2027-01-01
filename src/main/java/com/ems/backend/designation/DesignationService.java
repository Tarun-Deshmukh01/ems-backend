package com.ems.backend.designation;

import java.util.List;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.employee.EmploymentStatus;

import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.exception.ConflictException;
import com.ems.backend.common.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DesignationService {

    private final DesignationRepository designationRepository;

    private final EmployeeRepository employees;

    private final com.ems.backend.audit.AuditService audit;

    public DesignationService(
            com.ems.backend.audit.AuditService audit,
            DesignationRepository designationRepository, EmployeeRepository employees) {
        this.audit = audit;
        this.employees = employees;
        this.designationRepository = designationRepository;
    }

    @Transactional
    public DesignationResponse create(DesignationRequest request) {
        String name = request.name().trim();
        if (designationRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A designation with this name already exists.");
        }
        Designation designation = new Designation(name, clean(request.description()));
        applyMetadata(designation, request);
        designationRepository.save(designation);
        audit.record("Designation created", designation.getId());
        return DesignationResponse.from(designation);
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
        applyMetadata(designation, request);
        audit.record("Designation updated", id);
        designation.update(name, clean(request.description()));
        return DesignationResponse.from(designation);
    }

    @Transactional
    public DesignationResponse updateStatus(Long id, CatalogStatus status) {
        Designation designation = findDesignation(id);
        audit.record("Designation status changed", id);
        designation.setStatus(status);
        return DesignationResponse.from(designation);
    }

    private Designation findDesignation(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation details could not be found."));
    }

    @Transactional
    public void deactivate(Long id) {
        if (employees.existsByDesignationIdAndEmploymentStatus(id, EmploymentStatus.ACTIVE)) {
            throw new ConflictException("Reassign active employees before deactivating this designation.");
        }
        findDesignation(id).setStatus(CatalogStatus.INACTIVE);
        audit.record("Designation deactivated", id);
    }

    private void applyMetadata(Designation entity, DesignationRequest request) {
        if (request.code() != null) {
            String code = clean(request.code());
            entity.code = code == null ? null : code.toUpperCase(java.util.Locale.ROOT);
        }
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
