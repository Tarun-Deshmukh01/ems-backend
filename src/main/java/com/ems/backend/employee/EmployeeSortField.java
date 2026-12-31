package com.ems.backend.employee;

public enum EmployeeSortField {
    EMPLOYEE_CODE("employeeCode"),
    FIRST_NAME("firstName"),
    LAST_NAME("lastName"),
    DATE_OF_JOINING("dateOfJoining"),
    CREATED_AT("createdAt");

    private final String property;

    EmployeeSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }
}
