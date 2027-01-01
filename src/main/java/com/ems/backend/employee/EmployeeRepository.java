package com.ems.backend.employee;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Employee e where e.id = :id")
    java.util.Optional<Employee> lockEmployee(Long id);

    boolean existsByIdAndManagerId(Long id, Long managerId);

    boolean existsByDepartmentIdAndEmploymentStatus(Long id, EmploymentStatus status);

    boolean existsByDesignationIdAndEmploymentStatus(Long id, EmploymentStatus status);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmployeeCodeIgnoreCaseAndIdNot(String employeeCode, Long id);

    boolean existsByWorkEmailIgnoreCase(String workEmail);

    boolean existsByWorkEmailIgnoreCaseAndIdNot(String workEmail, Long id);
}
