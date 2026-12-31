package com.ems.backend.employee;

import java.time.LocalDate;

public record PersonalDetailsResponse(
        Long employeeId,
        String preferredName,
        String personalEmail,
        String phone,
        LocalDate dateOfBirth,
        String address,
        String emergencyContactName,
        String emergencyContactPhone) {

    static PersonalDetailsResponse from(Employee employee) {
        return new PersonalDetailsResponse(
                employee.getId(),
                employee.getPreferredName(),
                employee.getPersonalEmail(),
                employee.getPhone(),
                employee.getDateOfBirth(),
                employee.getAddress(),
                employee.getEmergencyContactName(),
                employee.getEmergencyContactPhone());
    }
}
