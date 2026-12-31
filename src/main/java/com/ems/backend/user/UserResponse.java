package com.ems.backend.user;

import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        UserStatus status,
        Long employeeId,
        Instant createdAt,
        Instant updatedAt,
        Instant lastLoginAt) {
}
