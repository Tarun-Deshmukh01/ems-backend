package com.ems.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Signup, login, session, and CSRF operations")
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;

    public AuthController(
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository) {
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
        this.csrfTokenRepository = csrfTokenRepository;
    }

    @GetMapping("/csrf")
    @Operation(description = "Fetch a CSRF token before calling POST endpoints. Signup and login rotate the token; fetch a new one afterward.")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(csrfToken.getToken());
    }

    @PostMapping("/signup")
    @Operation(
            description = "Requires the CSRF token from GET /api/auth/csrf in the X-CSRF-TOKEN header.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<AuthResponse> signup(
            @Valid @RequestBody SignupRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        AuthenticatedUser user = authService.signup(request);
        establishSession(user, servletRequest, servletResponse, false);
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.from(user));
    }

    @PostMapping("/login")
    @Operation(
            description = "Requires the CSRF token from GET /api/auth/csrf in the X-CSRF-TOKEN header.",
            security = @SecurityRequirement(name = "csrfToken"))
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        AuthenticatedUser user = authService.authenticate(request);
        establishSession(user, servletRequest, servletResponse, request.rememberMe());
        return AuthResponse.from(user);
    }

    @GetMapping("/me")
    @Operation(description = "Requires the authenticated session cookie established by signup or login.")
    public AuthResponse currentUser(@AuthenticationPrincipal AuthenticatedUser user) {
        return AuthResponse.from(user);
    }

    @PostMapping("/logout")
    @Operation(
            description = "Requires an authenticated session and the current CSRF token in the X-CSRF-TOKEN header.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    private void establishSession(
            AuthenticatedUser user,
            HttpServletRequest request,
            HttpServletResponse response,
            boolean rememberMe) {
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        csrfTokenRepository.saveToken(null, request, response);
        if (rememberMe) {
            request.getSession(true).setMaxInactiveInterval(14 * 24 * 60 * 60);
        }

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user,
                null,
                user.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    public record CsrfResponse(String token) {
    }

    public record AuthResponse(Long id, String fullName, String email) {

        static AuthResponse from(AuthenticatedUser user) {
            return new AuthResponse(user.id(), user.fullName(), user.email());
        }
    }
}
