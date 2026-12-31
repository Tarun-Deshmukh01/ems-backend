package com.ems.backend.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record PersonalDetailsUpdateRequest(
        @Size(max = 120) String preferredName,
        @Email @Size(max = 254) String personalEmail,
        @Size(max = 40) String phone,
        @Size(max = 4000) String address,
        @Size(max = 120) String emergencyContactName,
        @Size(max = 40) String emergencyContactPhone) {
}
