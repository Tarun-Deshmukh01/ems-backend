package com.ems.backend.payroll;

import java.time.LocalDate;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

interface PeriodRepository extends JpaRepository<PayrollPeriod, Long> {
    boolean existsByStartDate(LocalDate date);
}

interface PayrollRepository extends JpaRepository<EmployeePayroll, Long> {
    boolean existsByEmployeeIdAndPeriodId(Long employee, Long period);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from EmployeePayroll p where p.id = :id")
    Optional<EmployeePayroll> lockRecord(Long id);

    @EntityGraph(attributePaths = "period")
    @Query("""
            select p from EmployeePayroll p where (:employee is null or p.employeeId = :employee)
            and (:personal = false or p.approvedAt is not null)
            order by p.period.startDate desc, p.id desc
            """)
    Page<EmployeePayroll> list(Long employee, boolean personal, Pageable pageable);
}
