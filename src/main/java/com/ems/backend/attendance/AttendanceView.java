package com.ems.backend.attendance;

import java.time.Instant;
import java.time.LocalDate;

public record AttendanceView(Long id, Long employeeId, LocalDate attendanceDate, Instant checkInAt,
        Instant checkOutAt, Long workDurationMinutes, AttendanceStatus status, String remarks) {}
