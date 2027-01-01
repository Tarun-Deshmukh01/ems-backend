package com.ems.backend.leave;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

interface LeaveRepository extends JpaRepository<LeaveRequest, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeaveRequest l where l.id = :id")
    Optional<LeaveRequest> lockRecord(Long id);

    @Query("""
            select l from LeaveRequest l where (:employee is null or l.employeeId = :employee)
            and (:manager is null or l.employeeId in (select e.id from Employee e where e.manager.id = :manager))
            order by l.id desc
            """)
    Page<LeaveRequest> list(Long employee, Long manager, Pageable page);
}
