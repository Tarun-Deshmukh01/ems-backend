package com.ems.backend.attendance;

import java.time.LocalDate;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Attendance a where a.employeeId = :employee and a.attendanceDate = :day")
    Optional<Attendance> lockDay(Long employee, LocalDate day);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Attendance a where a.id = :id")
    Optional<Attendance> lockRecord(Long id);

    @Query("""
            select a from Attendance a where (:employee is null or a.employeeId = :employee)
            and (:manager is null or a.employeeId in (select e.id from Employee e where e.manager.id = :manager))
            and a.attendanceDate between :start and :end
            order by a.attendanceDate desc, a.id desc
            """)
    Page<Attendance> history(Long employee, Long manager, LocalDate start, LocalDate end, Pageable pageable);
}
