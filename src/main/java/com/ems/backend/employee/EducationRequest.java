package com.ems.backend.employee;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EducationRequest(
        @NotBlank @Size(max = 200) String institution,
        @NotBlank @Size(max = 120) String qualification,
        @Size(max = 160) String fieldOfStudy,
        LocalDate startDate,
        LocalDate endDate,
        @Size(max = 80) String grade,
        @Size(max = 1000) String description) {
}
