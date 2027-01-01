package com.ems.backend.department;

import java.time.Instant;

import com.ems.backend.common.CatalogStatus;

public record DepartmentResponse(
        Long id,
        String name,
        String description,
        String code,
        Long headId,
        CatalogStatus status,
        Instant createdAt,
        Instant updatedAt) {

    static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getDescription(),
                department.code,
                department.headId,
                department.getStatus(),
                department.getCreatedAt(),
                department.getUpdatedAt());
    }
}
