package com.ems.backend.employee;

import java.time.LocalDate;

public record ExperienceResponse(
        Long id,
        Long employeeId,
        String companyName,
        String jobTitle,
        String employmentType,
        LocalDate startDate,
        LocalDate endDate,
        String description) {

    static ExperienceResponse from(EmployeeExperience experience) {
        return new ExperienceResponse(
                experience.getId(),
                experience.getEmployee().getId(),
                experience.getCompanyName(),
                experience.getJobTitle(),
                experience.getEmploymentType(),
                experience.getStartDate(),
                experience.getEndDate(),
                experience.getDescription());
    }
}
