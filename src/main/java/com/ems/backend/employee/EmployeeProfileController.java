package com.ems.backend.employee;

import java.util.List;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Employee Profiles", description = "Personal, education, and experience profile sections")
public class EmployeeProfileController {

    private final EmployeeProfileService profileService;

    public EmployeeProfileController(EmployeeProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/api/v1/profile/me")
    public ApiResponse<PersonalDetailsResponse> myProfile(@AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return getPersonalDetails(profileService.ownId(requester), requester, request);
    }

    @PutMapping("/api/v1/profile/me")
    public ApiResponse<PersonalDetailsResponse> updateMine(@Valid @RequestBody PersonalDetailsUpdateRequest update,
            @AuthenticationPrincipal AuthenticatedUser requester, HttpServletRequest request) {
        return updatePersonalDetails(profileService.ownId(requester), update, requester, request);
    }

    @GetMapping({"/api/v1/employees/{employeeId}/profile/personal", "/api/v1/employees/{employeeId}/profile"})
    @Operation(description = "Personal details are visible only to the employee and administrators.")
    public ApiResponse<PersonalDetailsResponse> getPersonalDetails(
            @PathVariable Long employeeId,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Personal details fetched successfully.",
                profileService.getPersonalDetails(employeeId, requester),
                request.getRequestURI());
    }

    @PutMapping("/api/v1/employees/{employeeId}/profile/personal")
    @Operation(
            description = "Employees may update their preferred name and personal contact details. Administrators may also edit them.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<PersonalDetailsResponse> updatePersonalDetails(
            @PathVariable Long employeeId,
            @Valid @RequestBody PersonalDetailsUpdateRequest updateRequest,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Personal details updated successfully.",
                profileService.updatePersonalDetails(employeeId, updateRequest, requester),
                request.getRequestURI());
    }

    @GetMapping("/api/v1/employees/{employeeId}/education")
    @Operation(description = "Visible to ADMIN, the employee, and the employee's assigned manager.")
    public ApiResponse<List<EducationResponse>> listEducation(
            @PathVariable Long employeeId,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Education details fetched successfully.",
                profileService.listEducation(employeeId, requester),
                request.getRequestURI());
    }

    @PostMapping("/api/v1/employees/{employeeId}/education")
    @Operation(
            description = "ADMIN or the employee themselves may add education.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<EducationResponse>> addEducation(
            @PathVariable Long employeeId,
            @Valid @RequestBody EducationRequest educationRequest,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        ApiResponse<EducationResponse> response = ApiResponse.success(
                "Education details added successfully.",
                profileService.addEducation(employeeId, educationRequest, requester),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/api/v1/education/{id}")
    @Operation(
            description = "ADMIN or the owning employee may update education.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<EducationResponse> updateEducation(
            @PathVariable Long id,
            @Valid @RequestBody EducationRequest educationRequest,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Education details updated successfully.",
                profileService.updateEducation(id, educationRequest, requester),
                request.getRequestURI());
    }

    @DeleteMapping("/api/v1/education/{id}")
    @Operation(
            description = "ADMIN or the owning employee may delete education.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<Void>> deleteEducation(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        profileService.deleteEducation(id, requester);
        return ResponseEntity.ok(ApiResponse.success(
                "Education details deleted successfully.",
                null,
                request.getRequestURI()));
    }

    @GetMapping("/api/v1/employees/{employeeId}/experiences")
    @Operation(description = "Visible to ADMIN, the employee, and the employee's assigned manager.")
    public ApiResponse<List<ExperienceResponse>> listExperiences(
            @PathVariable Long employeeId,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Experience details fetched successfully.",
                profileService.listExperiences(employeeId, requester),
                request.getRequestURI());
    }

    @PostMapping("/api/v1/employees/{employeeId}/experiences")
    @Operation(
            description = "ADMIN or the employee themselves may add experience.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<ExperienceResponse>> addExperience(
            @PathVariable Long employeeId,
            @Valid @RequestBody ExperienceRequest experienceRequest,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        ApiResponse<ExperienceResponse> response = ApiResponse.success(
                "Experience details added successfully.",
                profileService.addExperience(employeeId, experienceRequest, requester),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/api/v1/experiences/{id}")
    @Operation(
            description = "ADMIN or the owning employee may update experience.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<ExperienceResponse> updateExperience(
            @PathVariable Long id,
            @Valid @RequestBody ExperienceRequest experienceRequest,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Experience details updated successfully.",
                profileService.updateExperience(id, experienceRequest, requester),
                request.getRequestURI());
    }

    @DeleteMapping("/api/v1/experiences/{id}")
    @Operation(
            description = "ADMIN or the owning employee may delete experience.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<Void>> deleteExperience(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        profileService.deleteExperience(id, requester);
        return ResponseEntity.ok(ApiResponse.success(
                "Experience details deleted successfully.",
                null,
                request.getRequestURI()));
    }
}
