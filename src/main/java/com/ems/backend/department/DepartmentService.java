package com.ems.backend.department;

import java.util.List;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.employee.EmploymentStatus;
import java.util.Locale;

import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.exception.ConflictException;
import com.ems.backend.common.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    private final EmployeeRepository employees;

    private final com.ems.backend.audit.AuditService audit;

    public DepartmentService(
            com.ems.backend.audit.AuditService audit,
            DepartmentRepository departmentRepository, EmployeeRepository employees) {
        this.audit = audit;
        this.employees = employees;
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = normalize(request.name());
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A department with this name already exists.");
        }
        Department department = new Department(name, clean(request.description()));
        applyMetadata(department, request);
        departmentRepository.save(department);
        audit.record("Department created", department.getId());
        return DepartmentResponse.from(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> findAll() {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse findById(Long id) {
        return DepartmentResponse.from(findDepartment(id));
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = findDepartment(id);
        String name = normalize(request.name());
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("A department with this name already exists.");
        }
        applyMetadata(department, request);
        audit.record("Department updated", id);
        department.update(name, clean(request.description()));
        return DepartmentResponse.from(department);
    }

    @Transactional
    public DepartmentResponse updateStatus(Long id, CatalogStatus status) {
        Department department = findDepartment(id);
        audit.record("Department status changed", id);
        department.setStatus(status);
        return DepartmentResponse.from(department);
    }

    private Department findDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department details could not be found."));
    }

    private String normalize(String value) {
        return value.trim();
    }

    @Transactional
    public void deactivate(Long id) {
        if (employees.existsByDepartmentIdAndEmploymentStatus(id, EmploymentStatus.ACTIVE)) {
            throw new ConflictException("Reassign active employees before deactivating this department.");
        }
        findDepartment(id).setStatus(CatalogStatus.INACTIVE);
        audit.record("Department deactivated", id);
    }

    private void applyMetadata(Department entity, DepartmentRequest request) {
        if (request.code() != null) {
            String code = clean(request.code());
            entity.code = code == null ? null : code.toUpperCase(java.util.Locale.ROOT);
        }
        if (request.headId() != null) {
            employees.findById(request.headId())
                    .filter(head -> head.getEmploymentStatus() == EmploymentStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("Active department head could not be found."));
            entity.headId = request.headId();
        }
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
