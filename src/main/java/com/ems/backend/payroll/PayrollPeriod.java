package com.ems.backend.payroll;

import java.time.LocalDate;
import java.time.YearMonth;
import jakarta.persistence.*;

@Entity
class PayrollPeriod {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    LocalDate startDate;
    LocalDate endDate;

    protected PayrollPeriod() {}

    PayrollPeriod(YearMonth month) {
        startDate = month.atDay(1);
        endDate = month.atEndOfMonth();
    }

    PayrollService.Period view() {
        return new PayrollService.Period(id, startDate, endDate);
    }
}
