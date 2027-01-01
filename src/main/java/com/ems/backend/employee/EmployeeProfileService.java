package com.ems.backend.employee;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ResourceNotFoundException;
import com.ems.backend.common.exception.UnauthorizedOperationException;
import com.ems.backend.user.UserRole;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeProfileService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeEducationRepository educationRepository;
    private final EmployeeExperienceRepository experienceRepository;

    public EmployeeProfileService(
            EmployeeRepository employeeRepository,
            EmployeeEducationRepository educationRepository,
            EmployeeExperienceRepository experienceRepository) {
        this.employeeRepository = employeeRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
    }

    @Transactional(readOnly = true)
    public PersonalDetailsResponse getPersonalDetails(Long employeeId, AuthenticatedUser requester) {
        Employee employee = findEmployee(employeeId);
        requireOwnerOrAdmin(employee, requester);
        return PersonalDetailsResponse.from(employee);
    }

    @Transactional
    public PersonalDetailsResponse updatePersonalDetails(
            Long employeeId,
            PersonalDetailsUpdateRequest request,
            AuthenticatedUser requester) {
        Employee employee = findEmployee(employeeId);
        requireOwnerOrAdmin(employee, requester);
        employee.updatePersonalDetails(
                clean(request.preferredName()),
                normalizeEmail(request.personalEmail()),
                clean(request.phone()),
                employee.getDateOfBirth(),
                clean(request.address()),
                clean(request.emergencyContactName()),
                clean(request.emergencyContactPhone()));
        return PersonalDetailsResponse.from(employee);
    }

    @Transactional(readOnly = true)
    public List<EducationResponse> listEducation(Long employeeId, AuthenticatedUser requester) {
        Employee employee = findEmployee(employeeId);
        requireCanReadProfessionalProfile(employee, requester);
        return educationRepository.findAllByEmployeeIdOrderByStartDateDescIdDesc(employeeId).stream()
                .map(EducationResponse::from)
                .toList();
    }

    @Transactional
    public EducationResponse addEducation(
            Long employeeId,
            EducationRequest request,
            AuthenticatedUser requester) {
        Employee employee = findEmployee(employeeId);
        requireOwnerOrAdmin(employee, requester);
        validateDates(request.startDate(), request.endDate());
        EmployeeEducation education = new EmployeeEducation(
                employee,
                request.institution().trim(),
                request.qualification().trim(),
                clean(request.fieldOfStudy()),
                request.startDate(),
                request.endDate(),
                clean(request.grade()),
                clean(request.description()));
        return EducationResponse.from(educationRepository.save(education));
    }

    @Transactional
    public EducationResponse updateEducation(
            Long id,
            EducationRequest request,
            AuthenticatedUser requester) {
        EmployeeEducation education = educationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Education details could not be found."));
        requireOwnerOrAdmin(education.getEmployee(), requester);
        validateDates(request.startDate(), request.endDate());
        education.update(
                request.institution().trim(),
                request.qualification().trim(),
                clean(request.fieldOfStudy()),
                request.startDate(),
                request.endDate(),
                clean(request.grade()),
                clean(request.description()));
        return EducationResponse.from(education);
    }

    @Transactional
    public void deleteEducation(Long id, AuthenticatedUser requester) {
        EmployeeEducation education = educationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Education details could not be found."));
        requireOwnerOrAdmin(education.getEmployee(), requester);
        educationRepository.delete(education);
    }

    @Transactional(readOnly = true)
    public List<ExperienceResponse> listExperiences(Long employeeId, AuthenticatedUser requester) {
        Employee employee = findEmployee(employeeId);
        requireCanReadProfessionalProfile(employee, requester);
        return experienceRepository.findAllByEmployeeIdOrderByStartDateDescIdDesc(employeeId).stream()
                .map(ExperienceResponse::from)
                .toList();
    }

    @Transactional
    public ExperienceResponse addExperience(
            Long employeeId,
            ExperienceRequest request,
            AuthenticatedUser requester) {
        Employee employee = findEmployee(employeeId);
        requireOwnerOrAdmin(employee, requester);
        validateDates(request.startDate(), request.endDate());
        EmployeeExperience experience = new EmployeeExperience(
                employee,
                request.companyName().trim(),
                request.jobTitle().trim(),
                clean(request.employmentType()),
                request.startDate(),
                request.endDate(),
                clean(request.description()));
        return ExperienceResponse.from(experienceRepository.save(experience));
    }

    @Transactional
    public ExperienceResponse updateExperience(
            Long id,
            ExperienceRequest request,
            AuthenticatedUser requester) {
        EmployeeExperience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Experience details could not be found."));
        requireOwnerOrAdmin(experience.getEmployee(), requester);
        validateDates(request.startDate(), request.endDate());
        experience.update(
                request.companyName().trim(),
                request.jobTitle().trim(),
                clean(request.employmentType()),
                request.startDate(),
                request.endDate(),
                clean(request.description()));
        return ExperienceResponse.from(experience);
    }

    @Transactional
    public void deleteExperience(Long id, AuthenticatedUser requester) {
        EmployeeExperience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Experience details could not be found."));
        requireOwnerOrAdmin(experience.getEmployee(), requester);
        experienceRepository.delete(experience);
    }

    Long ownId(AuthenticatedUser requester) {
        if (requester.employeeId() == null) {
            throw new ResourceNotFoundException("No employee profile is linked to this account.");
        }
        return requester.employeeId();
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee details could not be found."));
    }

    private void requireOwnerOrAdmin(Employee employee, AuthenticatedUser requester) {
        if (requester.role() != UserRole.ADMIN
                && !employee.getId().equals(requester.employeeId())) {
            throw new UnauthorizedOperationException(
                    "You do not have permission to change this employee's private profile.");
        }
    }

    private void requireCanReadProfessionalProfile(Employee employee, AuthenticatedUser requester) {
        if (requester.role() == UserRole.ADMIN
                || employee.getId().equals(requester.employeeId())
                || (requester.role() == UserRole.MANAGER
                        && employee.getManager() != null
                        && employee.getManager().getId().equals(requester.employeeId()))) {
            return;
        }
        throw new UnauthorizedOperationException(
                "You do not have permission to view this employee's profile.");
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException("The end date cannot be earlier than the start date.");
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
