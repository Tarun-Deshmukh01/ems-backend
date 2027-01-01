package com.ems.backend.designation;

import java.util.List;

import com.ems.backend.common.CatalogStatus;
import com.ems.backend.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

@RestController
@RequestMapping("/api/v1/designations")
@Tag(name = "Designations", description = "Authenticated designation directory; mutations require ADMIN role")
public class DesignationController {

    private final DesignationService designationService;

    public DesignationController(DesignationService designationService) {
        this.designationService = designationService;
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    public ApiResponse<Void> deactivate(@PathVariable Long id, HttpServletRequest request) {
        designationService.deactivate(id);
        return ApiResponse.success("Designation deactivated successfully.", null, request.getRequestURI());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<DesignationResponse>> create(
            @Valid @RequestBody DesignationRequest designationRequest,
            HttpServletRequest request) {
        ApiResponse<DesignationResponse> response = ApiResponse.success(
                "Designation created successfully.",
                designationService.create(designationRequest),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ApiResponse<List<DesignationResponse>> findAll(HttpServletRequest request) {
        return ApiResponse.success(
                "Designations fetched successfully.",
                designationService.findAll(),
                request.getRequestURI());
    }

    @GetMapping("/{id}")
    public ApiResponse<DesignationResponse> findById(
            @PathVariable Long id,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Designation details fetched successfully.",
                designationService.findById(id),
                request.getRequestURI());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<DesignationResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DesignationRequest designationRequest,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Designation updated successfully.",
                designationService.update(id, designationRequest),
                request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_CATALOGS')")
    @Operation(description = "ADMIN role required.", security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<DesignationResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam CatalogStatus status,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Designation status updated successfully.",
                designationService.updateStatus(id, status),
                request.getRequestURI());
    }
}
