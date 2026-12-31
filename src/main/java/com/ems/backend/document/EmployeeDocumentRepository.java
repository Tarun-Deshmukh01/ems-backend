package com.ems.backend.document;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {

    List<EmployeeDocument> findAllByEmployeeIdOrderByUploadedAtDescIdDesc(Long employeeId);
}
