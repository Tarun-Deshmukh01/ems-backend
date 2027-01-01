package com.ems.backend.employee;

import java.util.Locale;

import com.ems.backend.auth.AuthUserRepository;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ConflictException;
import com.ems.backend.common.exception.ResourceNotFoundException;
import com.ems.backend.common.exception.UnauthorizedOperationException;
import com.ems.backend.common.response.PageResponse;
import com.ems.backend.department.Department;
import com.ems.backend.department.DepartmentRepository;
import com.ems.backend.designation.Designation;
import com.ems.backend.designation.DesignationRepository;
import com.ems.backend.user.UserRole;
import com.ems.backend.user.UserStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    private static final int MAX_PAGE_SIZE = 100;

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final AuthUserRepository userRepository;

    private final com.ems.backend.audit.AuditService audit;

    public EmployeeService(
            com.ems.backend.audit.AuditService audit,
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            AuthUserRepository userRepository) {
        this.audit = audit;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        String employeeCode = normalizeEmployeeCode(request.employeeCode());
        String workEmail = normalizeEmail(request.workEmail());
        if (employeeRepository.existsByEmployeeCodeIgnoreCase(employeeCode)) {
            throw new ConflictException("An employee with this employee code already exists.");
        }
        if (employeeRepository.existsByWorkEmailIgnoreCase(workEmail)) {
            throw new ConflictException("An employee with this work email already exists.");
        }
        Employee employee = new Employee(
                employeeCode,
                request.firstName().trim(),
                clean(request.middleName()),
                request.lastName().trim(),
                workEmail,
                request.dateOfJoining(),
                request.employmentStatus(),
                findActiveDepartment(request.departmentId()),
                findActiveDesignation(request.designationId()),
                findManager(request.managerId(), null),
                clean(request.profilePhotoUrl()));
        employee.updatePersonalDetails(
                null,
                clean(request.personalEmail()),
                clean(request.phone()),
                request.dateOfBirth(),
                clean(request.address()),
                clean(request.emergencyContactName()),
                clean(request.emergencyContactPhone()));
        employeeRepository.save(employee);
        audit.record("Employee created", employee.getId());
        return EmployeeResponse.from(employee);
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeDirectoryResponse> findDirectory(
            int page,
            int size,
            String search,
            Long departmentId,
            Long designationId,
            EmploymentStatus status,
            Long managerId,
            EmployeeSortField sortBy,
            Sort.Direction direction,
            AuthenticatedUser requester) {
        validatePagination(page, size);
        boolean admin = requester.role() == UserRole.ADMIN;
        boolean manager = requester.role() == UserRole.MANAGER;
        Long scopedManagerId = manager ? requireLinkedEmployee(requester) : (admin ? managerId : null);
        boolean activeOnly = !admin;
        if (!admin && !manager) {
            scopedManagerId = null;
        }
        EmploymentStatus effectiveStatus = activeOnly && status == null
                ? EmploymentStatus.ACTIVE
                : status;
        Page<EmployeeDirectoryResponse> result = employeeRepository.findAll(
                        EmployeeSpecifications.search(
                                search,
                                departmentId,
                                designationId,
                                effectiveStatus,
                                scopedManagerId,
                                activeOnly),
                        PageRequest.of(page, size, Sort.by(direction, sortBy.property())))
                .map(EmployeeDirectoryResponse::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id, AuthenticatedUser requester) {
        Employee employee = findEmployee(id);
        requireSelfOrAdmin(employee, requester);
        return EmployeeResponse.from(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse findCurrentEmployee(AuthenticatedUser requester) {
        Long employeeId = requireLinkedEmployee(requester);
        return EmployeeResponse.from(findEmployee(employeeId));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findEmployee(id);
        String employeeCode = normalizeEmployeeCode(request.employeeCode());
        String workEmail = normalizeEmail(request.workEmail());
        if (employeeRepository.existsByEmployeeCodeIgnoreCaseAndIdNot(employeeCode, id)) {
            throw new ConflictException("An employee with this employee code already exists.");
        }
        if (employeeRepository.existsByWorkEmailIgnoreCaseAndIdNot(workEmail, id)) {
            throw new ConflictException("An employee with this work email already exists.");
        }
        employee.update(
                employeeCode,
                request.firstName().trim(),
                clean(request.middleName()),
                request.lastName().trim(),
                workEmail,
                request.dateOfJoining(),
                request.employmentStatus(),
                findActiveDepartment(request.departmentId()),
                findActiveDesignation(request.designationId()),
                findManager(request.managerId(), id),
                clean(request.profilePhotoUrl()));
        employee.updatePersonalDetails(
                employee.getPreferredName(),
                clean(request.personalEmail()),
                clean(request.phone()),
                request.dateOfBirth(),
                clean(request.address()),
                clean(request.emergencyContactName()),
                clean(request.emergencyContactPhone()));
        deactivateAccountIfSeparated(employee);
        audit.record("Employee updated", id);
        return EmployeeResponse.from(employee);
    }

    @Transactional
    public EmployeeResponse updateStatus(Long id, EmploymentStatus status) {
        Employee employee = findEmployee(id);
        employee.setEmploymentStatus(status);
        audit.record("Employee status changed to " + status, id);
        deactivateAccountIfSeparated(employee);
        return EmployeeResponse.from(employee);
    }

    @Transactional
    public void separate(Long id, EmploymentStatus status) {
        if (status != EmploymentStatus.RESIGNED && status != EmploymentStatus.TERMINATED) {
            throw new BusinessException("Select RESIGNED or TERMINATED.");
        }
        updateStatus(id, status);
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee details could not be found."));
    }

    private Department findActiveDepartment(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department details could not be found."));
        if (department.getStatus() != CatalogStatus.ACTIVE) {
            throw new BusinessException("An inactive department cannot be assigned to an employee.");
        }
        return department;
    }

    private Designation findActiveDesignation(Long id) {
        Designation designation = designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation details could not be found."));
        if (designation.getStatus() != CatalogStatus.ACTIVE) {
            throw new BusinessException("An inactive designation cannot be assigned to an employee.");
        }
        return designation;
    }

    private Employee findManager(Long managerId, Long employeeId) {
        if (managerId == null) {
            return null;
        }
        if (managerId.equals(employeeId)) {
            throw new BusinessException("An employee cannot be their own manager.");
        }
        Employee manager = findEmployee(managerId);
        Employee ancestor = manager;
        while (employeeId != null && ancestor != null) {
            if (ancestor.getId().equals(employeeId)) {
                throw new BusinessException("An employee cannot be assigned within their own reporting chain.");
            }
            ancestor = ancestor.getManager();
        }
        if (manager.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
            throw new BusinessException("An inactive employee cannot be assigned as a manager.");
        }
        userRepository.findByEmployeeId(managerId)
                .filter(user -> user.getRole() == UserRole.MANAGER && user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(
                        "The assigned manager must have an active manager account."));
        return manager;
    }

    private void requireSelfOrAdmin(Employee employee, AuthenticatedUser requester) {
        if (requester.role() != UserRole.ADMIN
                && !employee.getId().equals(requester.employeeId())) {
            throw new UnauthorizedOperationException(
                    "You do not have permission to view this employee's private details.");
        }
    }

    private Long requireLinkedEmployee(AuthenticatedUser requester) {
        if (requester.employeeId() == null) {
            throw new ResourceNotFoundException("No employee record is linked to this account.");
        }
        return requester.employeeId();
    }

    private void validatePagination(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException("Page must be zero or greater and size must be between 1 and 100.");
        }
    }

    private void deactivateAccountIfSeparated(Employee employee) {
        if (employee.getEmploymentStatus() == EmploymentStatus.RESIGNED
                || employee.getEmploymentStatus() == EmploymentStatus.TERMINATED) {
            userRepository.findByEmployeeId(employee.getId())
                    .ifPresent(user -> user.setStatus(UserStatus.INACTIVE));
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeEmployeeCode(String employeeCode) {
        return employeeCode.trim().toUpperCase(Locale.ROOT);
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
