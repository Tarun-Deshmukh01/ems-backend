package com.ems.backend.employee;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeEducationRepository extends JpaRepository<EmployeeEducation, Long> {

    List<EmployeeEducation> findAllByEmployeeIdOrderByStartDateDescIdDesc(Long employeeId);
}
