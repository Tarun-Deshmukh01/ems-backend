package com.ems.backend.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Email address is required.")
        @Email(message = "Please enter a valid email address.")
        @Size(max = 254, message = "Email address must be at most 254 characters.") String email,
        @NotBlank(message = "Password is required.") String password,
        boolean rememberMe) {
}
