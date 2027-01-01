package com.ems.backend.document;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Tag(name = "Employee Documents", description = "Private employee document uploads, downloads, and verification")
public class EmployeeDocumentController {

    private final EmployeeDocumentService documentService;

    public EmployeeDocumentController(EmployeeDocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(
            path = {"/v1/employees/{employeeId}/documents", "/v1/profile/documents"},
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            description = "PDF, JPEG, and PNG files up to 10 MB. Only ADMIN or the employee themselves may upload.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<EmployeeDocumentResponse>> upload(
            @PathVariable(required = false) Long employeeId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") String documentType,
            @RequestParam(required = false) String remarks,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        ApiResponse<EmployeeDocumentResponse> response = ApiResponse.success(
                "Document uploaded successfully.",
                documentService.upload(employeeId, file, documentType, remarks, requester),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping({"/v1/employees/{employeeId}/documents", "/v1/profile/documents"})
    @Operation(description = "Only ADMIN or the employee themselves may list document metadata.")
    public ApiResponse<List<EmployeeDocumentResponse>> list(
            @PathVariable(required = false) Long employeeId,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Documents fetched successfully.",
                documentService.list(employeeId, requester),
                request.getRequestURI());
    }

    @GetMapping({"/v1/documents/{id}/download", "/v1/profile/documents/{id}"})
    @Operation(description = "Only ADMIN or the document owner may download a document.")
    public ResponseEntity<byte[]> download(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser requester) {
        EmployeeDocumentService.DownloadedDocument document = documentService.download(id, requester);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(document.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .contentLength(document.content().length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(document.content());
    }

    @PatchMapping("/v1/documents/{id}/verification")
    @Operation(
            description = "ADMIN only. Verification status is PENDING, VERIFIED, or REJECTED.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ApiResponse<EmployeeDocumentResponse> verify(
            @PathVariable Long id,
            @Valid @RequestBody DocumentVerificationRequest verificationRequest,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        return ApiResponse.success(
                "Document verification updated successfully.",
                documentService.verify(id, verificationRequest, requester),
                request.getRequestURI());
    }

    @DeleteMapping({"/v1/documents/{id}", "/v1/profile/documents/{id}"})
    @Operation(
            description = "ADMIN only.",
            security = @SecurityRequirement(name = "csrfToken"))
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest request) {
        documentService.delete(id, requester);
        return ResponseEntity.ok(ApiResponse.success(
                "Document deleted successfully.",
                null,
                request.getRequestURI()));
    }
}
