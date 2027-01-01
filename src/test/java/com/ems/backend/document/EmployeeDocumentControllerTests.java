package com.ems.backend.document;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ems.backend.auth.AuthUser;
import com.ems.backend.auth.AuthUserRepository;
import com.ems.backend.department.Department;
import com.ems.backend.department.DepartmentRepository;
import com.ems.backend.designation.Designation;
import com.ems.backend.designation.DesignationRepository;
import com.ems.backend.employee.Employee;
import com.ems.backend.employee.EmployeeEducationRepository;
import com.ems.backend.employee.EmployeeExperienceRepository;
import com.ems.backend.employee.EmployeeRepository;
import com.ems.backend.employee.EmploymentStatus;
import com.ems.backend.user.UserRole;
import com.ems.backend.user.UserStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "app.documents.enabled=true",
        "app.documents.storage-path=${java.io.tmpdir}/ems-document-controller-tests"
})
@AutoConfigureMockMvc
class EmployeeDocumentControllerTests {

    private static final String PASSWORD = "StrongPassword1";
    private static final byte[] PDF_CONTENT = "%PDF-1.7\nTest document".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthUserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DesignationRepository designationRepository;

    @Autowired
    private EmployeeEducationRepository educationRepository;

    @Autowired
    private EmployeeExperienceRepository experienceRepository;

    @Autowired
    private EmployeeDocumentRepository documentRepository;

    @Autowired
    private DocumentFileStorage fileStorage;

    private Department department;
    private Designation designation;

    @BeforeEach
    void clearData() {
        documentRepository.findAll().forEach(document -> fileStorage.delete(document.getStorageKey()));
        documentRepository.deleteAll();
        userRepository.deleteAll();
        educationRepository.deleteAll();
        experienceRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
        designationRepository.deleteAll();
        department = departmentRepository.save(new Department("Engineering", null));
        designation = designationRepository.save(new Designation("Developer", null));
    }

    @AfterEach
    void removeStoredDocuments() {
        documentRepository.findAll().forEach(document -> fileStorage.delete(document.getStorageKey()));
        documentRepository.deleteAll();
    }

    @Test
    void ownerCanUploadListAndDownloadPrivateDocuments() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        AuthUser owner = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        MockHttpSession session = login(owner.getEmail());

        MvcResult upload = mockMvc.perform(multipart("/api/v1/employees/{id}/documents", employee.getId())
                        .file(pdfFile("identity.pdf"))
                        .param("documentType", "Identity document")
                        .param("remarks", "Uploaded by employee")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.documentType").value("Identity document"))
                .andExpect(jsonPath("$.data.originalFileName").value("identity.pdf"))
                .andExpect(jsonPath("$.data.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.data.verificationStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andReturn();
        JsonNode response = objectMapper.readTree(upload.getResponse().getContentAsString());
        long documentId = response.path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/profile/documents").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get("/api/v1/employees/{id}/documents", employee.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/v1/documents/{id}/download", documentId).session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(PDF_CONTENT));
    }

    @Test
    void documentDownloadsAreOwnerScopedAndAdminsCanVerifyAndDelete() throws Exception {
        Employee ownerEmployee = createEmployee("EMP-100", "Alex", "Morgan");
        Employee otherEmployee = createEmployee("EMP-200", "Casey", "Jones");
        AuthUser owner = createUser("alex@example.com", UserRole.EMPLOYEE, ownerEmployee.getId());
        AuthUser otherUser = createUser("casey@example.com", UserRole.EMPLOYEE, otherEmployee.getId());
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession ownerSession = login(owner.getEmail());
        MockHttpSession otherSession = login(otherUser.getEmail());
        MockHttpSession adminSession = login(admin.getEmail());

        MvcResult upload = mockMvc.perform(multipart("/api/v1/employees/{id}/documents", ownerEmployee.getId())
                        .file(pdfFile("proof.pdf"))
                        .param("documentType", "Proof")
                        .session(ownerSession)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();
        long documentId = objectMapper.readTree(upload.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/documents/{id}/download", documentId).session(otherSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/employees/{id}/documents", ownerEmployee.getId()).session(otherSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/documents/{id}/verification", documentId)
                        .session(ownerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"verificationStatus":"VERIFIED","remarks":"Reviewed"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/documents/{id}/verification", documentId)
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"verificationStatus":"VERIFIED","remarks":"Reviewed"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));

        mockMvc.perform(delete("/api/v1/documents/{id}", documentId)
                        .session(adminSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));
        mockMvc.perform(get("/api/v1/employees/{id}/documents", ownerEmployee.getId()).session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void uploadRejectsDisallowedExtensionsAndMismatchedMimeTypes() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        AuthUser owner = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        MockHttpSession session = login(owner.getEmail());

        mockMvc.perform(multipart("/api/v1/employees/{id}/documents", employee.getId())
                        .file(new MockMultipartFile(
                                "file", "identity.exe", "application/pdf", PDF_CONTENT))
                        .param("documentType", "Identity")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(multipart("/api/v1/employees/{id}/documents", employee.getId())
                        .file(new MockMultipartFile(
                                "file", "identity.pdf", "image/png", PDF_CONTENT))
                        .param("documentType", "Identity")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(multipart("/api/v1/employees/{id}/documents", employee.getId())
                        .file(new MockMultipartFile(
                                "file", "identity.pdf", "application/pdf", "not a pdf".getBytes(StandardCharsets.US_ASCII)))
                        .param("documentType", "Identity")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "The document content does not match its file type."));
    }

    @Test
    void uploadRejectsFilesLargerThanTenMegabytes() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        AuthUser owner = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        MockHttpSession session = login(owner.getEmail());
        byte[] oversizedPdf = new byte[10 * 1024 * 1024 + 1];
        byte[] signature = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(signature, 0, oversizedPdf, 0, signature.length);

        mockMvc.perform(multipart("/api/v1/employees/{id}/documents", employee.getId())
                        .file(new MockMultipartFile(
                                "file", "large.pdf", "application/pdf", oversizedPdf))
                        .param("documentType", "Large document")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Document files must not exceed 10 MB."));
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF_CONTENT);
    }

    private AuthUser createUser(String email, UserRole role, Long employeeId) {
        return userRepository.save(new AuthUser(
                "Test User",
                email,
                passwordEncoder.encode(PASSWORD),
                role,
                UserStatus.ACTIVE,
                employeeId));
    }

    private MockHttpSession login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private Employee createEmployee(String code, String firstName, String lastName) {
        return employeeRepository.save(new Employee(
                code,
                firstName,
                null,
                lastName,
                code.toLowerCase() + "@example.com",
                LocalDate.parse("2020-01-01"),
                EmploymentStatus.ACTIVE,
                department,
                designation,
                null,
                null));
    }
}
