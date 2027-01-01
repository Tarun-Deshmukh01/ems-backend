package com.ems.backend.payroll;

import java.math.BigDecimal;
import java.time.*;
import java.util.Currency;
import com.ems.backend.audit.AuditRepository;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.Workday;
import com.ems.backend.common.exception.*;
import com.ems.backend.common.response.PageResponse;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.user.UserRole;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PayrollService {
    private final PeriodRepository periods;
    private final PayrollRepository slips;
    private final EmployeeRepository employees;
    private final AuditRepository audit;

    private final com.ems.backend.notification.NotificationService notices;

    PayrollService(
            com.ems.backend.notification.NotificationService notices,
            PeriodRepository periods, PayrollRepository slips, EmployeeRepository employees, AuditRepository audit) {
        this.notices = notices;
        this.periods = periods;
        this.slips = slips;
        this.employees = employees;
        this.audit = audit;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public Period create(YearMonth month, Long actor) {
        if (month.getYear() < 1 || month.getYear() > 9999) throw new BusinessException("Enter a valid payroll year.");
        if (periods.existsByStartDate(month.atDay(1))) throw new ConflictException("Payroll period already exists.");
        var period = periods.save(new PayrollPeriod(month));
        audit.record(actor, "Payroll period created", period.id);
        return period.view();
    }

    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public PageResponse<Period> periods(int page, int size) {
        return PageResponse.from(periods.findAll(Workday.page(page, size)
                .withSort(Sort.by("startDate").descending())).map(PayrollPeriod::view));
    }

    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public Period period(Long id) {
        return requirePeriod(id).view();
    }

    private PayrollPeriod requirePeriod(Long id) {
        return periods.findById(id).orElseThrow(() -> new ResourceNotFoundException("Payroll period could not be found."));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public Slip process(Long periodId, Input input, Long actor) {
        PayrollPeriod period = requirePeriod(periodId);
        try {
            Currency.getInstance(input.currency());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Enter a valid currency code.");
        }
        employees.lockEmployee(input.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee details could not be found."));
        if (slips.existsByEmployeeIdAndPeriodId(input.employeeId(), periodId)) {
            throw new ConflictException("Payroll has already been processed for this employee and month.");
        }
        var slip = slips.save(new EmployeePayroll(period, input, actor));
        audit.record(actor, "Payroll processed", slip.id);
        return slip.view();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public Slip advance(Long id, boolean pay, Long actor) {
        var slip = slips.lockRecord(id).orElseThrow(PayrollService::missing);
        slip.advance(pay, actor);
        notices.notifyEmployee(slip.employeeId, "Payroll updated",
                pay ? "Your payroll was marked paid." : "Your payslip is available.", "PAYROLL");
        audit.record(actor, pay ? "Payroll marked paid" : "Payroll approved", id);
        return slip.view();
    }

    public Slip get(Long id, AuthenticatedUser user, boolean personal) {
        var slip = slips.findById(id).orElseThrow(PayrollService::missing);
        if ((personal || user.role() != UserRole.ADMIN)
                && (!slip.employeeId.equals(user.employeeId()) || slip.approvedAt == null)) throw missing();
        return slip.view();
    }

    public PageResponse<Slip> list(AuthenticatedUser user, boolean personal, Long employee, int page, int size) {
        if (personal) employee = Workday.employee(user);
        else if (user.role() != UserRole.ADMIN) throw new UnauthorizedOperationException("Payroll access denied.");
        return PageResponse.from(slips.list(employee, personal, Workday.page(page, size)).map(EmployeePayroll::view));
    }

    private static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("Payslip could not be found.");
    }

    public enum Status { PROCESSED, APPROVED, PAID }
    public record Period(Long id, LocalDate startDate, LocalDate endDate) {}
    public record Input(@NotNull @Positive Long employeeId, @NotNull @PositiveOrZero
            @Digits(integer = 17, fraction = 2) BigDecimal salary, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
    public record Slip(Long id, Long employeeId, Period period, BigDecimal basicSalary, BigDecimal grossSalary,
            BigDecimal netSalary, String currency, Status status, Instant processedAt, Instant approvedAt, Instant paidAt) {}
}
