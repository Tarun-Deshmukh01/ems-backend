package com.ems.backend.leave;

import java.time.*;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.audit.AuditRepository;
import com.ems.backend.common.Workday;
import com.ems.backend.common.exception.*;
import com.ems.backend.common.response.PageResponse;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.notification.NotificationService;
import com.ems.backend.user.UserRole;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LeaveService {
    private final LeaveRepository leaves;
    private final EmployeeRepository employees;
    private final NotificationService notices;
    private final AuditRepository audit;

    LeaveService(LeaveRepository leaves, EmployeeRepository employees, NotificationService notices, AuditRepository audit) {
        this.leaves = leaves;
        this.employees = employees;
        this.notices = notices;
        this.audit = audit;
    }

    public View apply(AuthenticatedUser user, Application input) {
        if (input.endDate().isBefore(input.startDate())) throw new BusinessException("End date must not precede start date.");
        var leave = leaves.save(new LeaveRequest(Workday.employee(user), input));
        audit.record(user.id(), "Leave requested", leave.id);
        return leave.view();
    }

    @Transactional(readOnly = true)
    public PageResponse<View> list(AuthenticatedUser user, boolean personal, int page, int size) {
        Long employee = personal ? Workday.employee(user) : null;
        Long manager = null;
        if (!personal && user.role() != UserRole.ADMIN) {
            if (user.role() != UserRole.MANAGER) throw new UnauthorizedOperationException("Leave access denied.");
            manager = Workday.employee(user);
        }
        return PageResponse.from(leaves.list(employee, manager, Workday.page(page, size)).map(LeaveRequest::view));
    }

    @PreAuthorize("hasAnyRole('ADMIN','MANAGER') and @roleAccess.allows(authentication, 'REVIEW_LEAVE')")
    public View review(Long id, Review input, AuthenticatedUser user) {
        var leave = leaves.lockRecord(id).orElseThrow(() -> new ResourceNotFoundException("Leave request could not be found."));
        if (leave.employeeId.equals(user.employeeId()) || (user.role() != UserRole.ADMIN
                && !employees.existsByIdAndManagerId(leave.employeeId, Workday.employee(user)))) {
            throw new UnauthorizedOperationException("You cannot review this leave request.");
        }
        if (leave.status != Status.PENDING) throw new ConflictException("This leave request has already been reviewed.");
        if (input.status() == Status.PENDING) throw new BusinessException("Select APPROVED or REJECTED.");
        leave.status = input.status();
        leave.reviewComments = input.comments();
        leave.reviewedBy = user.id();
        leave.reviewedAt = Instant.now();
        audit.record(user.id(), "Leave " + leave.status, leave.id);
        notices.notifyEmployee(leave.employeeId, "Leave reviewed",
                leave.status == Status.APPROVED ? "Your leave request was approved." : "Your leave request was rejected.", "LEAVE");
        return leave.view();
    }

    public enum Status { PENDING, APPROVED, REJECTED }
    public record Application(@NotBlank @Size(max = 80) String leaveType, @NotNull LocalDate startDate,
            @NotNull LocalDate endDate, @NotBlank @Size(max = 1000) String reason) {}
    public record Review(@NotNull Status status, @Size(max = 1000) String comments) {}
    public record View(Long id, Long employeeId, String leaveType, LocalDate startDate, LocalDate endDate,
            String reason, Status status, Long reviewedBy, String reviewComments, Instant createdAt, Instant reviewedAt) {}
}
