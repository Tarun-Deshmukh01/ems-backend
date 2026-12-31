package com.ems.backend.employee;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeExperienceRepository extends JpaRepository<EmployeeExperience, Long> {

    List<EmployeeExperience> findAllByEmployeeIdOrderByStartDateDescIdDesc(Long employeeId);
}
