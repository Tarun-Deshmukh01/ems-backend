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

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @org.junit.jupiter.api.AfterEach
    void clearOperationalRecords() {
        jdbc.update("delete from employee_payroll");
        jdbc.update("delete from payroll_period");
        jdbc.update("delete from leave_requests");
        jdbc.update("delete from attendance");
    }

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
        admin = userRepository.findById(admin.getId()).orElseThrow();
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

    @Test
    void adminPasswordChangeInvalidatesEmployeeSession() throws Exception {
        Employee employee = createEmployee("EMP-901", "Alex", "Morgan");
        AuthUser user = createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId());
        MockHttpSession session = login(user.getEmail());
        mockMvc.perform(get("/api/v1/profile/me").session(session)).andExpect(status().isOk());
        String path = "/api/v1/users/" + user.getId() + "/password";
        String body = "{\"password\":\"replacement-pass\"}";
        mockMvc.perform(patch(path).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        var admin = login(createUser("admin@example.com", UserRole.ADMIN, null).getEmail());
        mockMvc.perform(patch(path).session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.password").doesNotExist());
        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/employees/" + employee.getId()).session(admin).with(csrf())
                        .param("status", "RESIGNED"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/employees/" + employee.getId()).session(admin))
                .andExpect(jsonPath("$.data.employmentStatus").value("RESIGNED"));
    }

    @Test
    void attendanceUsesLinkedEmployeeAndPreventsDuplicatePunches() throws Exception {
        Employee employee = createEmployee("EMP-910", "Alex", "Morgan");
        var session = login(createUser("attendance@example.com", UserRole.ASSOCIATE, employee.getId()).getEmail());
        String root = "/api/v1/attendance";
        mockMvc.perform(post(root + "/check-out").session(session).with(csrf())).andExpect(status().isBadRequest());
        mockMvc.perform(post(root + "/check-in").session(session).with(csrf()).param("employeeId", "9999"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.employeeId").value(employee.getId()));
        mockMvc.perform(post(root + "/check-in").session(session).with(csrf())).andExpect(status().isConflict());
        mockMvc.perform(post(root + "/check-out").session(session).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.workDurationMinutes").value(0));
        mockMvc.perform(post(root + "/check-out").session(session).with(csrf())).andExpect(status().isConflict());
        mockMvc.perform(get(root + "/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(get(root + "/team").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void monthlyPayrollIsPrivateAndRequiresApprovalBeforePayment() throws Exception {
        var admin = login(createUser("admin@example.com", UserRole.ADMIN, null).getEmail());
        var employee = createEmployee("EMP-920", "Alex", "Morgan");
        var owner = login(createUser("alex@example.com", UserRole.EMPLOYEE, employee.getId()).getEmail());
        var other = login(createUser("other@example.com", UserRole.MANAGER,
                createEmployee("EMP-921", "Jamie", "Smith").getId()).getEmail());
        String root = "/api/v1/payroll";
        String period = mockMvc.perform(post(root + "/periods").session(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"month\":\"2027-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String path = root + "/periods/" + objectMapper.readTree(period).at("/data/id").asLong() + "/process";
        String input = """
                {"employeeId":%d,"salary":43210.75,"currency":"INR","netSalary":1}
                """.formatted(employee.getId());
        String response = mockMvc.perform(post(path).session(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.netSalary").value(43210.75))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(post(path).session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isConflict());
        long id = objectMapper.readTree(response).at("/data/id").asLong();
        mockMvc.perform(get("/api/v1/dashboard/admin").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats[0].value").value("2"))
                .andExpect(jsonPath("$.data.stats[6].value").value("1"));
        mockMvc.perform(get("/api/v1/dashboard/admin").session(other)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/manager").session(other)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats[0].value").value("0"));
        String slip = root + "/" + id;
        mockMvc.perform(post(slip + "/mark-paid").session(admin).with(csrf())).andExpect(status().isConflict());
        mockMvc.perform(post(slip + "/approve").session(owner).with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(post(slip + "/approve").session(admin).with(csrf())).andExpect(status().isOk());
        mockMvc.perform(get(root + "/me/" + id).session(other)).andExpect(status().isNotFound());
        mockMvc.perform(post(slip + "/mark-paid").session(admin).with(csrf())).andExpect(status().isOk());
        mockMvc.perform(get(root + "/me").session(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].status").value("PAID"));
    }

    @Test
    void leaveReviewAndNotificationAreScoped() throws Exception {
        var admin = login(createUser("admin@example.com", UserRole.ADMIN, null).getEmail());
        var owner = login(createUser("own@example.com", UserRole.EMPLOYEE,
                createEmployee("EMP-931", "Alex", "Morgan").getId()).getEmail());
        var manager = login(createUser("manager@example.com", UserRole.MANAGER,
                createEmployee("EMP-932", "Jamie", "Smith").getId()).getEmail());
        String root = "/api/v1/leaves";
        String response = mockMvc.perform(post(root).session(owner).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"leaveType":"Personal","startDate":"2027-02-03","endDate":"2027-02-04","reason":"Family"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String path = root + "/" + objectMapper.readTree(response).at("/data/id").asLong() + "/review";
        String body = "{\"status\":\"APPROVED\"}";
        mockMvc.perform(put(path).session(manager).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(put(path).session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mockMvc.perform(put(path).session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        String inbox = "/api/v1/notifications";
        String notices = mockMvc.perform(get(inbox).session(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].notificationType").value("LEAVE"))
                .andReturn().getResponse().getContentAsString();
        String read = inbox + "/" + objectMapper.readTree(notices).at("/data/content/0/id").asLong() + "/read";
        mockMvc.perform(patch(read).session(manager).with(csrf())).andExpect(status().isNotFound());
        mockMvc.perform(patch(read).session(owner).with(csrf())).andExpect(status().isOk());
        mockMvc.perform(get(inbox + "/unread-count").session(owner)).andExpect(jsonPath("$.data").value(0));
        mockMvc.perform(get("/api/v1/audit-logs").session(owner)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-logs").session(admin)).andExpect(status().isOk());
    }

    @Test
    void simultaneousCheckInsCreateOneRecord() throws Exception {
        var employee = createEmployee("EMP-939", "Alex", "Morgan");
        var user = createUser("concurrent@example.com", UserRole.EMPLOYEE, employee.getId());
        var first = login(user.getEmail());
        var second = login(user.getEmail());
        var start = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var results = java.util.stream.Stream.of(first, second).map(session -> pool.submit(() -> {
                start.await(5, java.util.concurrent.TimeUnit.SECONDS);
                return mockMvc.perform(post("/api/v1/attendance/check-in").session(session).with(csrf()))
                        .andReturn().getResponse().getStatus();
            })).toList();
            org.junit.jupiter.api.Assertions.assertEquals(java.util.Set.of(200, 409),
                    java.util.Set.of(results.get(0).get(), results.get(1).get()));
        }
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbc.queryForObject(
                "select count(*) from attendance where employee_id = ?", Integer.class, employee.getId()));
    }

    @Test
    void permissionRevocationTakesEffectWithinSession() throws Exception {
        var admin = login(createUser("admin@example.com", UserRole.ADMIN, null).getEmail());
        jdbc.update("delete from role_permissions where role_name = 'ADMIN' and permission_name = 'READ_AUDIT'");
        try {
            mockMvc.perform(get("/api/v1/audit-logs").session(admin)).andExpect(status().isForbidden());
        } finally {
            jdbc.update("insert into role_permissions(role_name, permission_name) values ('ADMIN','READ_AUDIT')");
        }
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
