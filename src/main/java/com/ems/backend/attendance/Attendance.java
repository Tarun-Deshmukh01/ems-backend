package com.ems.backend.attendance;

import java.time.*;
import jakarta.persistence.*;
import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ConflictException;

@Entity
class Attendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long employeeId;
    LocalDate attendanceDate;
    Instant checkInAt;
    Instant checkOutAt;
    Long workDurationMinutes;
    @Enumerated(EnumType.STRING)
    AttendanceStatus status;
    String remarks;
    Instant createdAt;
    Instant updatedAt;

    protected Attendance() {}

    Attendance(Long employee, LocalDate day, Instant now) {
        employeeId = employee;
        attendanceDate = day;
        checkInAt = createdAt = updatedAt = now;
        status = AttendanceStatus.PRESENT;
    }

    void checkout(Instant now) {
        if (checkOutAt != null) throw new ConflictException("You have already checked out for today.");
        setTimes(checkInAt, now);
        updatedAt = now;
    }

    void setTimes(Instant start, Instant end) {
        if (end != null && !end.isAfter(start)) {
            throw new BusinessException("Check-out must be later than check-in.");
        }
        checkInAt = start;
        checkOutAt = end;
        workDurationMinutes = end == null ? null : Duration.between(start, end).toMinutes();
    }

    AttendanceView view() {
        return new AttendanceView(id, employeeId, attendanceDate, checkInAt, checkOutAt,
                workDurationMinutes, status, remarks);
    }
}
