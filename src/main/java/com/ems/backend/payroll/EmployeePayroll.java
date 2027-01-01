package com.ems.backend.payroll;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;
import com.ems.backend.common.exception.ConflictException;

@Entity
class EmployeePayroll {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long employeeId;
    @ManyToOne(fetch = FetchType.LAZY)
    PayrollPeriod period;
    @Column(precision = 19, scale = 2)
    BigDecimal salary;
    String currency;
    @Enumerated(EnumType.STRING)
    PayrollService.Status status;
    Instant processedAt;
    Long processedBy;
    Instant approvedAt;
    Long approvedBy;
    Instant paidAt;
    Long paidBy;

    protected EmployeePayroll() {}

    EmployeePayroll(PayrollPeriod period, PayrollService.Input input, Long actor) {
        employeeId = input.employeeId();
        this.period = period;
        salary = input.salary().setScale(2);
        currency = input.currency();
        processedAt = Instant.now();
        processedBy = actor;
        status = PayrollService.Status.PROCESSED;
    }

    void advance(boolean pay, Long actor) {
        if (pay && status == PayrollService.Status.APPROVED) {
            paidAt = Instant.now();
            paidBy = actor;
            status = PayrollService.Status.PAID;
        } else if (!pay && status == PayrollService.Status.PROCESSED) {
            approvedAt = Instant.now();
            approvedBy = actor;
            status = PayrollService.Status.APPROVED;
        } else {
            throw new ConflictException("This payroll action is not allowed in the current status.");
        }
    }

    PayrollService.Slip view() {
        return new PayrollService.Slip(id, employeeId, period.view(), salary, salary, salary, currency,
                status, processedAt, approvedAt, paidAt);
    }
}
