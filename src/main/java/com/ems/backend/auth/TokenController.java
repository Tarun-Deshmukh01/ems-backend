package com.ems.backend.auth;

import com.ems.backend.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class TokenController {
    private final TokenService tokens;

    TokenController(TokenService tokens) {
        this.tokens = tokens;
    }

    @PostMapping("/login")
    public ApiResponse<TokenService.Tokens> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        return ApiResponse.success("Login successful.", tokens.login(body), request.getRequestURI());
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenService.Tokens> refresh(@Valid @RequestBody Refresh body, HttpServletRequest request) {
        return ApiResponse.success("Session refreshed successfully.", tokens.refresh(body.refreshToken()), request.getRequestURI());
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearer")
    public ApiResponse<AuthController.AuthResponse> me(@AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request) {
        return ApiResponse.success("Current user fetched successfully.", AuthController.AuthResponse.from(user),
                request.getRequestURI());
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "bearer")
    public ApiResponse<Void> logout(@RequestHeader("Authorization") String authorization, HttpServletRequest request) {
        tokens.logout(authorization.substring(7));
        return ApiResponse.success("Logged out successfully.", null, request.getRequestURI());
    }

    public record Refresh(@NotBlank @Size(max = 128) String refreshToken) {}
}
