package com.ems.backend.attendance;

import java.time.*;
import java.time.temporal.ChronoUnit;
import com.ems.backend.audit.AuditRepository;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.Workday;
import com.ems.backend.common.exception.*;
import com.ems.backend.common.response.PageResponse;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.user.UserRole;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AttendanceService {
    private final AttendanceRepository records;
    private final EmployeeRepository employees;
    private final Workday workday;
    private final AuditRepository audit;

    AttendanceService(AttendanceRepository records, EmployeeRepository employees, Workday workday, AuditRepository audit) {
        this.records = records;
        this.employees = employees;
        this.workday = workday;
        this.audit = audit;
    }

    @Transactional
    public AttendanceView punch(AuthenticatedUser user, boolean entering) {
        Long employee = Workday.employee(user);
        employees.lockEmployee(employee).orElseThrow(() -> new ResourceNotFoundException("Employee details could not be found."));
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        LocalDate day = workday.date(now);
        var existing = records.lockDay(employee, day);
        if (entering) {
            if (existing.isPresent()) throw new ConflictException("You have already checked in for today.");
            return records.saveAndFlush(new Attendance(employee, day, now)).view();
        }
        Attendance record = existing.orElseThrow(() ->
                new BusinessException("You cannot check out because no check-in record was found."));
        record.checkout(now);
        return record.view();
    }

    public AttendanceView today(AuthenticatedUser user) {
        return records.findByEmployeeIdAndAttendanceDate(Workday.employee(user), workday.date(Instant.now()))
                .map(Attendance::view).orElse(null);
    }

    public PageResponse<AttendanceView> history(AuthenticatedUser user, Long employee, boolean personal,
            LocalDate start, LocalDate end, int page, int size) {
        Long manager = null;
        if (personal) {
            employee = Workday.employee(user);
        } else if (user.role() == UserRole.MANAGER) {
            manager = Workday.employee(user);
            if (employee != null && !employees.existsByIdAndManagerId(employee, manager)) throw denied();
        } else if (user.role() != UserRole.ADMIN) {
            throw denied();
        }
        if (start == null) start = LocalDate.of(1, 1, 1);
        if (end == null) end = LocalDate.of(9999, 12, 31);
        if (end.isBefore(start)) throw new BusinessException("End date must not precede start date.");
        return PageResponse.from(records.history(employee, manager, start, end, Workday.page(page, size))
                .map(Attendance::view));
    }

    public AttendanceView get(Long id, AuthenticatedUser user) {
        Attendance record = records.findById(id).orElseThrow(AttendanceService::missing);
        if (user.role() != UserRole.ADMIN && !record.employeeId.equals(user.employeeId())
                && !(user.role() == UserRole.MANAGER && employees.existsByIdAndManagerId(
                        record.employeeId, Workday.employee(user)))) throw denied();
        return record.view();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'CORRECT_ATTENDANCE')")
    public AttendanceView correct(Long id, Correction change, AuthenticatedUser user) {
        Attendance record = records.lockRecord(id).orElseThrow(AttendanceService::missing);
        if (!workday.date(change.checkInAt()).equals(record.attendanceDate)
                || (change.checkOutAt() != null && !workday.date(change.checkOutAt()).equals(record.attendanceDate))) {
            throw new BusinessException("Attendance times must belong to the recorded workday.");
        }
        record.setTimes(change.checkInAt(), change.checkOutAt());
        record.status = change.status();
        record.remarks = change.remarks().trim();
        record.updatedAt = Instant.now();
        audit.record(user.id(), "Attendance corrected", id);
        return record.view();
    }

    private static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("Attendance record could not be found.");
    }

    private static UnauthorizedOperationException denied() {
        return new UnauthorizedOperationException("You do not have permission to view this attendance.");
    }

    public record Correction(@NotNull @PastOrPresent Instant checkInAt, @PastOrPresent Instant checkOutAt,
            @NotNull AttendanceStatus status, @NotBlank @Size(max = 500) String remarks) {}
}
