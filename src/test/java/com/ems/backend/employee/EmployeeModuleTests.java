package com.ems.backend.employee;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ems.backend.auth.AuthUser;
import com.ems.backend.auth.AuthUserRepository;
import com.ems.backend.department.Department;
import com.ems.backend.department.DepartmentRepository;
import com.ems.backend.designation.Designation;
import com.ems.backend.designation.DesignationRepository;
import com.ems.backend.document.EmployeeDocumentRepository;
import com.ems.backend.user.UserRole;
import com.ems.backend.user.UserStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeModuleTests {

    private static final String PASSWORD = "StrongPassword1";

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

    private Department department;
    private Designation designation;

    @BeforeEach
    void clearData() {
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

    @Test
    void administratorsCanCreateCatalogsButOtherRolesCannot() throws Exception {
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession adminSession = login(admin.getEmail());

        mockMvc.perform(post("/api/v1/departments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"People","description":"People operations"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("People"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        createUser("employee@example.com", UserRole.EMPLOYEE, null);
        MockHttpSession employeeSession = login("employee@example.com");
        mockMvc.perform(post("/api/v1/departments")
                        .session(employeeSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Finance"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/v1/employees")
                        .session(employeeSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employeeRequest("EMP-100"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void anExistingSessionLosesAdminPrivilegesAfterRoleChange() throws Exception {
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession session = login(admin.getEmail());
        admin.setRole(UserRole.EMPLOYEE);
        userRepository.save(admin);

        mockMvc.perform(post("/api/v1/departments")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Finance"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCreateAndListUseValidatedPagedDirectoryResponses() throws Exception {
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession session = login(admin.getEmail());

        mockMvc.perform(post("/api/v1/employees")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employeeRequest("EMP-100"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.employeeCode").value("EMP-100"))
                .andExpect(jsonPath("$.data.personalEmail").value("alex.personal@example.com"));

        mockMvc.perform(get("/api/v1/employees/directory")
                        .session(session)
                        .param("page", "0")
                        .param("size", "10")
                        .param("search", "alex"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].fullName").value("Alex Morgan"))
                .andExpect(jsonPath("$.data.content[0].personalEmail").doesNotExist())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void duplicateEmployeeCodesReturnConflict() throws Exception {
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession session = login(admin.getEmail());
        String request = objectMapper.writeValueAsString(employeeRequest("emp-100"));

        mockMvc.perform(post("/api/v1/employees")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.employeeCode").value("EMP-100"));
        mockMvc.perform(post("/api/v1/employees")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "An employee with this employee code already exists."));
    }

    @Test
    void employeesCanOnlyReadTheirOwnPrivateDetails() throws Exception {
        Employee ownedEmployee = createEmployee("EMP-100", "Alex", "Morgan");
        Employee otherEmployee = createEmployee("EMP-200", "Casey", "Jones");
        AuthUser user = createUser("alex@example.com", UserRole.EMPLOYEE, ownedEmployee.getId());
        MockHttpSession session = login(user.getEmail());

        mockMvc.perform(get("/api/v1/employees/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.employeeCode").value("EMP-100"));

        mockMvc.perform(get("/api/v1/employees/" + otherEmployee.getId()).session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(
                        "You do not have permission to view this employee's private details."));
    }

    @Test
    void terminatingAnEmployeeDisablesTheirAccountSession() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession employeeSession = login("alex@example.com");
        MockHttpSession adminSession = login(admin.getEmail());

        mockMvc.perform(patch("/api/v1/employees/" + employee.getId() + "/status")
                        .session(adminSession)
                        .with(csrf())
                        .param("status", "TERMINATED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.employmentStatus").value("TERMINATED"));

        mockMvc.perform(get("/api/auth/me").session(employeeSession))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void linkedEmployeesCanManageOwnProfileSections() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        AuthUser user = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        MockHttpSession session = login(user.getEmail());

        mockMvc.perform(put("/api/v1/employees/" + employee.getId() + "/profile/personal")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "preferredName":"Alex",
                                  "personalEmail":"alex.personal@example.com",
                                  "phone":"555-0101",
                                  "address":"123 Main Street",
                                  "emergencyContactName":"Jordan Morgan",
                                  "emergencyContactPhone":"555-0102"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Alex"))
                .andExpect(jsonPath("$.data.lastName").value("Morgan"))
                .andExpect(jsonPath("$.data.workEmail").value("emp-100@example.com"))
                .andExpect(jsonPath("$.data.preferredName").value("Alex"))
                .andExpect(jsonPath("$.data.personalEmail").value("alex.personal@example.com"));

        mockMvc.perform(post("/api/v1/employees/" + employee.getId() + "/education")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "institution":"Example University",
                                  "qualification":"Bachelor",
                                  "fieldOfStudy":"Computer Science",
                                  "startDate":"2015-09-01",
                                  "endDate":"2019-06-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.institution").value("Example University"));

        mockMvc.perform(post("/api/v1/employees/" + employee.getId() + "/experiences")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName":"Example Corp",
                                  "jobTitle":"Engineer",
                                  "employmentType":"FULL_TIME",
                                  "startDate":"2020-01-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.jobTitle").value("Engineer"));
    }

    @Test
    void personalDetailsArePrivateAndProfileDateRangesAreValidated() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        Employee otherEmployee = createEmployee("EMP-200", "Casey", "Jones");
        AuthUser user = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        MockHttpSession session = login(user.getEmail());

        mockMvc.perform(get("/api/v1/employees/" + otherEmployee.getId() + "/profile/personal")
                        .session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/employees/" + employee.getId() + "/education")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "institution":"Example University",
                                  "qualification":"Bachelor",
                                  "startDate":"2019-06-01",
                                  "endDate":"2015-09-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/v1/employees/" + employee.getId() + "/experiences")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName":"Example Corp",
                                  "jobTitle":"Engineer",
                                  "startDate":"2022-01-01",
                                  "endDate":"2020-01-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void managerCanReadAssignedTeamEducationButCannotModifyIt() throws Exception {
        Employee managerEmployee = createEmployee("MGR-1", "Morgan", "Manager");
        Employee reportEmployee = createEmployee("EMP-100", "Alex", "Morgan");
        reportEmployee.update(
                reportEmployee.getEmployeeCode(),
                reportEmployee.getFirstName(),
                reportEmployee.getMiddleName(),
                reportEmployee.getLastName(),
                reportEmployee.getWorkEmail(),
                reportEmployee.getDateOfJoining(),
                reportEmployee.getEmploymentStatus(),
                department,
                designation,
                managerEmployee,
                reportEmployee.getProfilePhotoUrl());
        employeeRepository.save(reportEmployee);
        createUser("manager@example.com", UserRole.MANAGER, managerEmployee.getId());
        MockHttpSession managerSession = login("manager@example.com");
        educationRepository.save(new EmployeeEducation(
                reportEmployee,
                "Example University",
                "Bachelor",
                "Engineering",
                LocalDate.parse("2015-09-01"),
                LocalDate.parse("2019-06-01"),
                null,
                null));

        mockMvc.perform(get("/api/v1/employees/" + reportEmployee.getId() + "/education")
                        .session(managerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].institution").value("Example University"));
        mockMvc.perform(get("/api/v1/employees/directory").session(managerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].employeeCode").value("EMP-100"));
        mockMvc.perform(post("/api/v1/employees/" + reportEmployee.getId() + "/education")
                        .session(managerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"institution":"Other","qualification":"Degree"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorCanProvisionEmployeeAccounts() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession session = login(admin.getEmail());

        mockMvc.perform(post("/api/v1/users")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName":"Alex Morgan",
                                  "email":"alex@example.com",
                                  "password":"StrongPassword1",
                                  "role":"EMPLOYEE",
                                  "employeeId":%d
                                }
                                """.formatted(employee.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data.employeeId").value(employee.getId()))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void changingAUserRoleRefreshesTheirExistingSession() throws Exception {
        Employee employee = createEmployee("EMP-100", "Alex", "Morgan");
        AuthUser employeeUser = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        AuthUser admin = createUser("admin@example.com", UserRole.ADMIN, null);
        MockHttpSession employeeSession = login(employeeUser.getEmail());
        MockHttpSession adminSession = login(admin.getEmail());

        mockMvc.perform(patch("/api/v1/users/" + employeeUser.getId() + "/role")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"MANAGER"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MANAGER"));

        mockMvc.perform(get("/api/auth/me").session(employeeSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MANAGER"));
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
        Employee employee = new Employee(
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
                null);
        employee.updatePersonalDetails(
                null,
                "private@example.com",
                "555-0100",
                LocalDate.parse("1990-01-01"),
                "private address",
                "Emergency Contact",
                "555-0101");
        return employeeRepository.save(employee);
    }

    private EmployeeRequest employeeRequest(String code) {
        return new EmployeeRequest(
                code,
                "Alex",
                null,
                "Morgan",
                "alex.work@example.com",
                "alex.personal@example.com",
                "555-0100",
                LocalDate.parse("1990-01-01"),
                LocalDate.parse("2020-01-01"),
                EmploymentStatus.ACTIVE,
                null,
                "Private address",
                "Emergency Contact",
                "555-0101",
                department.getId(),
                designation.getId(),
                null);
    }
}
