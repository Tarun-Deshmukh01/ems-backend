package com.ems.backend.employee;

import java.time.LocalDate;

public record PersonalDetailsResponse(
        Long employeeId,
        String firstName,
        String middleName,
        String lastName,
        String preferredName,
        String workEmail,
        String personalEmail,
        String phone,
        LocalDate dateOfBirth,
        String address,
        String emergencyContactName,
        String emergencyContactPhone) {

    static PersonalDetailsResponse from(Employee employee) {
        return new PersonalDetailsResponse(
                employee.getId(),
                employee.getFirstName(),
                employee.getMiddleName(),
                employee.getLastName(),
                employee.getPreferredName(),
                employee.getWorkEmail(),
                employee.getPersonalEmail(),
                employee.getPhone(),
                employee.getDateOfBirth(),
                employee.getAddress(),
                employee.getEmergencyContactName(),
                employee.getEmergencyContactPhone());
    }
}
