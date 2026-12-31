package com.ems.backend.employee;

import java.time.LocalDate;

public record EducationResponse(
        Long id,
        Long employeeId,
        String institution,
        String qualification,
        String fieldOfStudy,
        LocalDate startDate,
        LocalDate endDate,
        String grade,
        String description) {

    static EducationResponse from(EmployeeEducation education) {
        return new EducationResponse(
                education.getId(),
                education.getEmployee().getId(),
                education.getInstitution(),
                education.getQualification(),
                education.getFieldOfStudy(),
                education.getStartDate(),
                education.getEndDate(),
                education.getGrade(),
                education.getDescription());
    }
}
