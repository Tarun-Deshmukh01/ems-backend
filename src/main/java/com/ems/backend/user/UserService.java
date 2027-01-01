package com.ems.backend.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.ems.backend.auth.AuthUser;
import com.ems.backend.auth.AuthUserRepository;
import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ConflictException;
import com.ems.backend.common.exception.ResourceNotFoundException;
import com.ems.backend.employee.EmploymentStatus;
import com.ems.backend.employee.EmployeeRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final AuthUserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    private final com.ems.backend.audit.AuditService audit;

    public UserService(
            com.ems.backend.audit.AuditService audit,
            AuthUserRepository userRepository,
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder) {
        this.audit = audit;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email address already exists.");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("Password must be no more than 72 UTF-8 bytes.");
        }
        validateEmployeeLink(request.role(), request.employeeId(), null);

        AuthUser user = new AuthUser(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                request.role(),
                UserStatus.ACTIVE,
                request.employeeId());
        try {
            userRepository.saveAndFlush(user);
            audit.record("User created", user.getId());
            return toResponse(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("The account could not be created because it conflicts with existing data.");
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return toResponse(findUser(id));
    }

    @Transactional
    public UserResponse updateRole(Long id, UserRole role, Long employeeId, Long actorId) {
        AuthUser user = findUser(id);
        if (role == UserRole.ADMIN && (employeeId != null || user.getEmployeeId() != null)) {
            throw new BusinessException("Administrator accounts cannot be linked to an employee record.");
        }
        if (user.getId().equals(actorId) && role != UserRole.ADMIN) {
            throw new BusinessException("You cannot remove your own administrator role.");
        }
        if (user.getRole() == UserRole.ADMIN && role != UserRole.ADMIN) {
            requireAnotherActiveAdmin(user.getId());
        }
        Long linkedEmployeeId = role == UserRole.ADMIN
                ? null
                : employeeId != null ? employeeId : user.getEmployeeId();
        if (role != UserRole.ADMIN) {
            validateEmployeeLink(role, linkedEmployeeId, user.getId());
        }
        audit.record("User role changed to " + role, id);
        user.setRole(role);
        user.setEmployeeId(linkedEmployeeId);
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateStatus(Long id, UserStatus status, Long actorId) {
        AuthUser user = findUser(id);
        if (user.getId().equals(actorId) && status != UserStatus.ACTIVE) {
            throw new BusinessException("You cannot deactivate your own account.");
        }
        if (status == UserStatus.ACTIVE && user.getRole() != UserRole.ADMIN) {
            validateEmployeeLink(user.getRole(), user.getEmployeeId(), user.getId());
        }
        if (user.getRole() == UserRole.ADMIN
                && user.getStatus() == UserStatus.ACTIVE
                && status != UserStatus.ACTIVE) {
            requireAnotherActiveAdmin(user.getId());
        }
        audit.record("User status changed to " + status, id);
        user.setStatus(status);
        return toResponse(user);
    }

    private void validateEmployeeLink(UserRole role, Long employeeId, Long excludeUserId) {
        if (role == UserRole.ADMIN) {
            if (employeeId != null) {
                throw new BusinessException("Administrator accounts cannot be linked to an employee record.");
            }
            return;
        }
        if (employeeId == null) {
            throw new BusinessException("An employee record is required for this role.");
        }
        var employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee details could not be found."));
        if (employee.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
            throw new BusinessException("An active employee record is required for this account.");
        }
        if (userRepository.findByEmployeeId(employeeId)
                .filter(user -> !user.getId().equals(excludeUserId))
                .isPresent()) {
            throw new ConflictException("An account is already linked to this employee.");
        }
    }

    private void requireAnotherActiveAdmin(Long excludedId) {
        long remainingAdmins = userRepository.lockByRoleAndStatus(UserRole.ADMIN, UserStatus.ACTIVE).stream()
                .filter(user -> !user.getId().equals(excludedId))
                .count();
        if (remainingAdmins == 0) {
            throw new ConflictException("At least one active administrator account must remain.");
        }
    }

    @Transactional
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_USERS')")
    public void replacePassword(Long id, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("Password must be no more than 72 UTF-8 bytes.");
        }
        audit.record("Password changed", id);
        findUser(id).replacePassword(passwordEncoder.encode(password));
    }

    private AuthUser findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account details could not be found."));
    }

    private UserResponse toResponse(AuthUser user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getEmployeeId(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getLastLoginAt());
    }
}
