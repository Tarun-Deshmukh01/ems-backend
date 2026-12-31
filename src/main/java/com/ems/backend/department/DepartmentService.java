package com.ems.backend.department;

import java.util.List;
import java.util.Locale;

import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.exception.ConflictException;
import com.ems.backend.common.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = normalize(request.name());
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A department with this name already exists.");
        }
        return DepartmentResponse.from(departmentRepository.save(
                new Department(name, clean(request.description()))));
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
        department.update(name, clean(request.description()));
        return DepartmentResponse.from(department);
    }

    @Transactional
    public DepartmentResponse updateStatus(Long id, CatalogStatus status) {
        Department department = findDepartment(id);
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

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
