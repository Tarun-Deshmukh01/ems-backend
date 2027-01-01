package com.ems.backend.document;

import java.util.List;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ResourceNotFoundException;
import com.ems.backend.common.exception.UnauthorizedOperationException;
import com.ems.backend.employee.Employee;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.user.UserRole;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EmployeeDocumentService {

    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final DocumentFileStorage fileStorage;
    private final boolean documentsEnabled;

    private final com.ems.backend.audit.AuditService audit;

    public EmployeeDocumentService(
            com.ems.backend.audit.AuditService audit,
            EmployeeDocumentRepository documentRepository,
            EmployeeRepository employeeRepository,
            DocumentFileStorage fileStorage,
            @Value("${app.documents.enabled:false}") boolean documentsEnabled) {
        this.audit = audit;
        this.documentRepository = documentRepository;
        this.employeeRepository = employeeRepository;
        this.fileStorage = fileStorage;
        this.documentsEnabled = documentsEnabled;
    }

    @Transactional
    public EmployeeDocumentResponse upload(
            Long employeeId,
            MultipartFile file,
            String documentType,
            String remarks,
            AuthenticatedUser requester) {
        ensureEnabled();
        Employee employee = findEmployee(employeeId == null ? com.ems.backend.common.Workday.employee(requester) : employeeId);
        requireOwnerOrAdmin(employee, requester);
        String normalizedType = requireText(documentType, "Document type is required.", 120);
        String normalizedRemarks = normalizeOptional(remarks, 1000, "Remarks");
        DocumentFileStorage.StoredFile storedFile = fileStorage.store(file);
        EmployeeDocument document = new EmployeeDocument(
                employee,
                normalizedType,
                storedFile.originalFileName(),
                storedFile.storageKey(),
                storedFile.contentType(),
                storedFile.fileSize(),
                requester.id(),
                normalizedRemarks);
        try {
            documentRepository.saveAndFlush(document);
            audit.record("Document uploaded", document.getId());
            return EmployeeDocumentResponse.from(document);
        } catch (DataAccessException exception) {
            cleanupStoredFile(storedFile.storageKey(), exception);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<EmployeeDocumentResponse> list(Long employeeId, AuthenticatedUser requester) {
        ensureEnabled();
        Employee employee = findEmployee(employeeId == null ? com.ems.backend.common.Workday.employee(requester) : employeeId);
        requireOwnerOrAdmin(employee, requester);
        return documentRepository.findAllByEmployeeIdOrderByUploadedAtDescIdDesc(employee.getId()).stream()
                .map(EmployeeDocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DownloadedDocument download(Long id, AuthenticatedUser requester) {
        ensureEnabled();
        EmployeeDocument document = findDocument(id);
        requireOwnerOrAdmin(document.getEmployee(), requester);
        return new DownloadedDocument(
                fileStorage.read(document.getStorageKey()),
                document.getOriginalFileName(),
                document.getContentType());
    }

    @Transactional
    public EmployeeDocumentResponse verify(
            Long id,
            DocumentVerificationRequest request,
            AuthenticatedUser requester) {
        ensureEnabled();
        requireAdministrator(requester);
        EmployeeDocument document = findDocument(id);
        if (request.verificationStatus() == null) {
            throw new BusinessException("Verification status is required.");
        }
        audit.record("Document verification changed", id);
        document.updateVerification(
                request.verificationStatus(),
                request.remarks() == null
                        ? document.getRemarks()
                        : normalizeOptional(request.remarks(), 1000, "Remarks"));
        return EmployeeDocumentResponse.from(document);
    }

    @Transactional
    public void delete(Long id, AuthenticatedUser requester) {
        ensureEnabled();
        requireAdministrator(requester);
        EmployeeDocument document = findDocument(id);
        String storageKey = document.getStorageKey();
        audit.record("Document deleted", id);
        documentRepository.delete(document);
        documentRepository.flush();
        fileStorage.delete(storageKey);
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee details could not be found."));
    }

    private EmployeeDocument findDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document details could not be found."));
    }

    private void requireOwnerOrAdmin(Employee employee, AuthenticatedUser requester) {
        if (requester.role() != UserRole.ADMIN
                && !employee.getId().equals(requester.employeeId())) {
            throw new UnauthorizedOperationException(
                    "You do not have permission to access this employee's documents.");
        }
    }

    private void requireAdministrator(AuthenticatedUser requester) {
        if (requester.role() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException(
                    "Only administrators can verify or delete employee documents.");
        }
    }

    private void ensureEnabled() {
        if (!documentsEnabled) {
            throw new DocumentStorageDisabledException();
        }
    }

    private String requireText(String value, String message, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException("Document type must not exceed 120 characters.");
        }
        return normalized;
    }

    private String normalizeOptional(String value, int maxLength, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return normalized;
    }

    private void cleanupStoredFile(String storageKey, DataAccessException originalException) {
        try {
            fileStorage.delete(storageKey);
        } catch (DocumentStorageException cleanupException) {
            originalException.addSuppressed(cleanupException);
        }
    }

    public record DownloadedDocument(byte[] content, String fileName, String contentType) {
    }
}
