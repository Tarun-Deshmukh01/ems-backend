package com.ems.backend.document;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentVerificationRequest(
        @NotNull DocumentVerificationStatus verificationStatus,
        @Size(max = 1000) String remarks) {
}
