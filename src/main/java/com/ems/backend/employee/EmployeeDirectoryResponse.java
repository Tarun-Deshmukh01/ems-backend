package com.ems.backend.employee;

import com.ems.backend.common.CatalogStatus;

public record EmployeeDirectoryResponse(
        Long id,
        String employeeCode,
        String fullName,
        EmploymentStatus employmentStatus,
        String departmentName,
        CatalogStatus departmentStatus,
        String designationName,
        CatalogStatus designationStatus) {

    static EmployeeDirectoryResponse from(Employee employee) {
        return new EmployeeDirectoryResponse(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getEmploymentStatus(),
                employee.getDepartment().getName(),
                employee.getDepartment().getStatus(),
                employee.getDesignation().getName(),
                employee.getDesignation().getStatus());
    }
}
