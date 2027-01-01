package com.ems.backend.leave;

import java.time.*;
import jakarta.persistence.*;

@Entity
@Table(name = "leave_requests")
class LeaveRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long employeeId;
    String leaveType;
    LocalDate startDate;
    LocalDate endDate;
    String reason;
    @Enumerated(EnumType.STRING)
    LeaveService.Status status;
    Long reviewedBy;
    String reviewComments;
    Instant createdAt;
    Instant reviewedAt;

    protected LeaveRequest() {}

    LeaveRequest(Long employee, LeaveService.Application body) {
        employeeId = employee;
        leaveType = body.leaveType().trim();
        startDate = body.startDate();
        endDate = body.endDate();
        reason = body.reason().trim();
        status = LeaveService.Status.PENDING;
        createdAt = Instant.now();
    }

    LeaveService.View view() {
        return new LeaveService.View(id, employeeId, leaveType, startDate, endDate, reason, status,
                reviewedBy, reviewComments, createdAt, reviewedAt);
    }
}
