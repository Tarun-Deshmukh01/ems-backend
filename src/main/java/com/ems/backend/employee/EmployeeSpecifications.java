package com.ems.backend.employee;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    static Specification<Employee> search(
            String search,
            Long departmentId,
            Long designationId,
            EmploymentStatus status,
            Long managerId,
            boolean activeOnly) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("employeeCode")), pattern),
                        builder.like(builder.lower(root.get("firstName")), pattern),
                        builder.like(builder.lower(root.get("middleName")), pattern),
                        builder.like(builder.lower(root.get("lastName")), pattern)));
            }
            if (departmentId != null) {
                predicates.add(builder.equal(root.get("department").get("id"), departmentId));
            }
            if (designationId != null) {
                predicates.add(builder.equal(root.get("designation").get("id"), designationId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("employmentStatus"), status));
            }
            if (managerId != null) {
                predicates.add(builder.equal(root.get("manager").get("id"), managerId));
            }
            if (activeOnly) {
                predicates.add(root.get("employmentStatus").in(
                        EmploymentStatus.ACTIVE,
                        EmploymentStatus.ON_LEAVE));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
