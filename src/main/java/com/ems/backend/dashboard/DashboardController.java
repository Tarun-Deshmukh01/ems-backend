package com.ems.backend.dashboard;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController

@Tag(name = "Dashboard", description = "Dashboard data for the authenticated account")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping({"/api/dashboard", "/api/v1/dashboard/summary"})
    @Operation(description = "Uses the current account role and employee assignment.")
    public ApiResponse<DashboardResponse> getDashboard(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Dashboard summary fetched successfully.",
                dashboardService.getDashboard(user),
                request.getRequestURI());
    }

    @GetMapping("/api/v1/dashboard/admin")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DashboardResponse> admin(@AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request) {
        return getDashboard(user, request);
    }

    @GetMapping("/api/v1/dashboard/manager")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('MANAGER')")
    public ApiResponse<DashboardResponse> manager(@AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request) {
        return getDashboard(user, request);
    }

    @GetMapping("/api/v1/dashboard/employee")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('EMPLOYEE')")
    public ApiResponse<DashboardResponse> employee(@AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request) {
        return getDashboard(user, request);
    }

    @GetMapping("/api/v1/dashboard/associate")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ASSOCIATE')")
    public ApiResponse<DashboardResponse> associate(@AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request) {
        return getDashboard(user, request);
    }
}
