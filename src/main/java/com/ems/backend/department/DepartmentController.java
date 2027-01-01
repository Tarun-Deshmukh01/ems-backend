package com.ems.backend.department;

import java.util.List;

import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/v1/departments")
@Tag(name = "Departments", description = "Authenticated department directory; mutations require ADMIN role")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    public ApiResponse<Void> deactivate(@PathVariable Long id, HttpServletRequest request) {
        departmentService.deactivate(id);
        return ApiResponse.success("Department deactivated successfully.", null, request.getRequestURI());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<DepartmentResponse>> create(
            @Valid @RequestBody DepartmentRequest departmentRequest,
            HttpServletRequest request) {
        ApiResponse<DepartmentResponse> response = ApiResponse.success(
                "Department created successfully.",
                departmentService.create(departmentRequest),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ApiResponse<List<DepartmentResponse>> findAll(HttpServletRequest request) {
        return ApiResponse.success(
                "Departments fetched successfully.",
                departmentService.findAll(),
                request.getRequestURI());
    }

    @GetMapping("/{id}")
    public ApiResponse<DepartmentResponse> findById(
            @PathVariable Long id,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Department details fetched successfully.",
                departmentService.findById(id),
                request.getRequestURI());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<DepartmentResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest departmentRequest,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Department updated successfully.",
                departmentService.update(id, departmentRequest),
                request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<DepartmentResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam CatalogStatus status,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Department status updated successfully.",
                departmentService.updateStatus(id, status),
                request.getRequestURI());
    }
}
