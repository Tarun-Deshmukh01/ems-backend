package com.ems.backend.document;

import java.time.Instant;

public record EmployeeDocumentResponse(
        Long id,
        Long employeeId,
        String documentType,
        String originalFileName,
        String contentType,
        long fileSize,
        Long uploadedBy,
        Instant uploadedAt,
        DocumentVerificationStatus verificationStatus,
        String remarks) {

    static EmployeeDocumentResponse from(EmployeeDocument document) {
        return new EmployeeDocumentResponse(
                document.getId(),
                document.getEmployee().getId(),
                document.getDocumentType(),
                document.getOriginalFileName(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedBy(),
                document.getUploadedAt(),
                document.getVerificationStatus(),
                document.getRemarks());
    }
}
