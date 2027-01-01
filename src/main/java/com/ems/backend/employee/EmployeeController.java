package com.ems.backend.employee;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.ApiResponse;
import com.ems.backend.common.response.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/employees")
@Tag(
        name = "Employees",
        description = "ADMIN-managed employee records, employee-owned private details, and a privacy-limited directory")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_EMPLOYEES')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<EmployeeResponse>> create(
            @Valid @RequestBody EmployeeRequest employeeRequest,
            HttpServletRequest request) {
        ApiResponse<EmployeeResponse> response = ApiResponse.success(
                "Employee created successfully.",
                employeeService.create(employeeRequest),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping({"", "/directory"})
    @Operation(description = "Returns a paginated directory without personal contact or salary information. Managers only see assigned direct reports.")
    public ApiResponse<PageResponse<EmployeeDirectoryResponse>> findDirectory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) EmploymentStatus status,
            @RequestParam(required = false) Long managerId,
            @RequestParam(defaultValue = "CREATED_AT") EmployeeSortField sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Employees fetched successfully.",
                employeeService.findDirectory(
                        page,
                        size,
                        search,
                        departmentId,
                        designationId,
                        status,
                        managerId,
                        sortBy,
                        direction,
                        requester),
                request.getRequestURI());
    }

    @GetMapping("/me")
    @Operation(description = "Returns the employee record linked to the authenticated account.")
    public ApiResponse<EmployeeResponse> findCurrentEmployee(
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Employee profile fetched successfully.",
                employeeService.findCurrentEmployee(requester),
                request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(description = "Only ADMIN users or the employee themselves can see private employee details.")
    public ApiResponse<EmployeeResponse> findById(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Employee details fetched successfully.",
                employeeService.findById(id, requester),
                request.getRequestURI());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_EMPLOYEES')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<EmployeeResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest employeeRequest,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Employee details updated successfully.",
                employeeService.update(id, employeeRequest),
                request.getRequestURI());
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_EMPLOYEES')")
    @Operation(description = "Preserves employee history. Specify RESIGNED or TERMINATED.")
    public ApiResponse<Void> separate(@PathVariable Long id, @RequestParam EmploymentStatus status,
            HttpServletRequest request) {
        employeeService.separate(id, status);
        return ApiResponse.success("Employee deactivated successfully.", null, request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_EMPLOYEES')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<EmployeeResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam EmploymentStatus status,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Employee status updated successfully.",
                employeeService.updateStatus(id, status),
                request.getRequestURI());
    }
}
