package com.ems.backend.employee;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExperienceRequest(
        @NotBlank @Size(max = 200) String companyName,
        @NotBlank @Size(max = 160) String jobTitle,
        @Size(max = 40) String employmentType,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        @Size(max = 2000) String description) {
}
