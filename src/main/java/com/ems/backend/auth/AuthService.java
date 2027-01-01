package com.ems.backend.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.ems.backend.user.UserStatus;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthenticatedUser authenticate(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCredentialsException();
        }
        String email = normalizeEmail(request.email());
        AuthUser user = userRepository.findByEmail(email)
                .filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        user.recordLogin();
        return toAuthenticatedUser(user);
    }

    AuthenticatedUser current(Long id) {
        return userRepository.findById(id)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .map(this::toAuthenticatedUser)
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException(
                        "Authentication required."));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private AuthenticatedUser toAuthenticatedUser(AuthUser user) {
        return new AuthenticatedUser(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getEmployeeId(), user.getCredentialVersion());
    }
}
