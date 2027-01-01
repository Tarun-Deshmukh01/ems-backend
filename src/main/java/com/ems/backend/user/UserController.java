package com.ems.backend.user;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "ADMIN-only account provisioning, role management, and status management")
@PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_USERS')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PatchMapping("/{id}/password")
    @Operation(description = "ADMIN only. Invalidates previous sessions and tokens.")
    public ApiResponse<Void> replacePassword(@PathVariable Long id, @Valid @RequestBody PasswordChange body,
            HttpServletRequest request) {
        userService.replacePassword(id, body.password());
        return ApiResponse.success("Password changed successfully.", null, request.getRequestURI());
    }

    public record PasswordChange(@jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(min = 8, max = 72) String password) {}

    @PostMapping
    @Operation(
            description = "Creates an account. Non-administrator accounts must be linked to an employee record.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody CreateUserRequest createRequest,
            HttpServletRequest request) {
        ApiResponse<UserResponse> response = ApiResponse.success(
                "Account created successfully.",
                userService.createUser(createRequest),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(description = "ADMIN role required. Returns an account without password or password-hash data.")
    public ApiResponse<UserResponse> getUser(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponse.success(
                "Account details fetched successfully.",
                userService.getUser(id),
                request.getRequestURI());
    }

    @PatchMapping("/{id}/role")
    @Operation(
            description = "ADMIN role required. At least one active administrator must remain.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<UserResponse> updateRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest updateRequest,
            @AuthenticationPrincipal AuthenticatedUser actor,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Account role updated successfully.",
                userService.updateRole(id, updateRequest.role(), updateRequest.employeeId(), actor.id()),
                request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @Operation(
            description = "ADMIN role required. At least one active administrator must remain.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<UserResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest updateRequest,
            @AuthenticationPrincipal AuthenticatedUser actor,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Account status updated successfully.",
                userService.updateStatus(id, updateRequest.status(), actor.id()),
                request.getRequestURI());
    }

    public record UpdateUserRoleRequest(
            @jakarta.validation.constraints.NotNull UserRole role,
            Long employeeId) {
    }

    public record UpdateUserStatusRequest(@jakarta.validation.constraints.NotNull UserStatus status) {
    }
}
