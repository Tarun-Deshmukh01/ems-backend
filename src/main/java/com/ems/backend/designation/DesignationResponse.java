package com.ems.backend.designation;

import java.time.Instant;

import com.ems.backend.common.CatalogStatus;

public record DesignationResponse(
        Long id,
        String name,
        String description,
        String code,
        CatalogStatus status,
        Instant createdAt,
        Instant updatedAt) {

    static DesignationResponse from(Designation designation) {
        return new DesignationResponse(
                designation.getId(),
                designation.getName(),
                designation.getDescription(),
                designation.code,
                designation.getStatus(),
                designation.getCreatedAt(),
                designation.getUpdatedAt());
    }
}
