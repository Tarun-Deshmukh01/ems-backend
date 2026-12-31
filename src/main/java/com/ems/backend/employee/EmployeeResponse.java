package com.ems.backend.employee;

import java.time.Instant;
import java.time.LocalDate;

import com.ems.backend.common.CatalogStatus;

public record EmployeeResponse(
        Long id,
        String employeeCode,
        String firstName,
        String middleName,
        String lastName,
        String preferredName,
        String workEmail,
        String personalEmail,
        String phone,
        LocalDate dateOfBirth,
        LocalDate dateOfJoining,
        EmploymentStatus employmentStatus,
        String profilePhotoUrl,
        String address,
        String emergencyContactName,
        String emergencyContactPhone,
        Long departmentId,
        String departmentName,
        CatalogStatus departmentStatus,
        Long designationId,
        String designationName,
        CatalogStatus designationStatus,
        Long managerId,
        Instant createdAt,
        Instant updatedAt) {

    static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFirstName(),
                employee.getMiddleName(),
                employee.getLastName(),
                employee.getPreferredName(),
                employee.getWorkEmail(),
                employee.getPersonalEmail(),
                employee.getPhone(),
                employee.getDateOfBirth(),
                employee.getDateOfJoining(),
                employee.getEmploymentStatus(),
                employee.getProfilePhotoUrl(),
                employee.getAddress(),
                employee.getEmergencyContactName(),
                employee.getEmergencyContactPhone(),
                employee.getDepartment().getId(),
                employee.getDepartment().getName(),
                employee.getDepartment().getStatus(),
                employee.getDesignation().getId(),
                employee.getDesignation().getName(),
                employee.getDesignation().getStatus(),
                employee.getManager() == null ? null : employee.getManager().getId(),
                employee.getCreatedAt(),
                employee.getUpdatedAt());
    }
}
