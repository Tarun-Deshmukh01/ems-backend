package com.ems.backend.employee;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

public record EmployeeRequest(
        @NotBlank @Size(max = 40) String employeeCode,
        @NotBlank @Size(max = 120) String firstName,
        @Size(max = 120) String middleName,
        @NotBlank @Size(max = 120) String lastName,
        @NotBlank @Email @Size(max = 254) String workEmail,
        @Email @Size(max = 254) String personalEmail,
        @Size(max = 40) String phone,
        @Past LocalDate dateOfBirth,
        @NotNull LocalDate dateOfJoining,
        @NotNull EmploymentStatus employmentStatus,
        @Size(max = 1000) String profilePhotoUrl,
        @Size(max = 4000) String address,
        @Size(max = 120) String emergencyContactName,
        @Size(max = 40) String emergencyContactPhone,
        @NotNull Long departmentId,
        @NotNull Long designationId,
        Long managerId) {
}
