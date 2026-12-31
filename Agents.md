# EMS Backend Development Specification

## 1. Project Overview

Develop a complete, secure, scalable, and production-ready Employee Management System (EMS) backend.

**Frontend URL:** https://ems-frontend-hmrs.vercel.app/

The backend must provide REST APIs for the existing React frontend.

The backend will be responsible for:
- Business logic
- Database operations
- Authentication and authorization
- Data validation
- Employee management
- Attendance management
- Payroll management
- Dashboard statistics
- Success and error messages
- Data security
- API response management

**Important:** Never expose raw database messages, SQL errors, Hibernate exceptions, or internal server errors directly to the frontend.

All user-facing messages must be generated and managed by backend application logic.

---

## 2. Technology Stack

Use the following technologies:

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 3.5.x | Backend framework |
| Spring Data JPA | Database operations |
| PostgreSQL | Database |
| Spring Security | Security |
| JWT | Authentication |
| Maven | Build management |
| Hibernate | ORM |
| Jakarta Validation | Request validation |
| Flyway | Database migrations |
| Swagger / OpenAPI | API documentation |
| JUnit 5 | Unit testing |
| Mockito | Mock testing |

Use compatible stable dependencies.

---

## 3. Project Architecture

Follow a layered architecture.

Request flow:

Frontend → Controller → Service → Repository → Database

Response flow:

Database → Entity → Service → DTO → Controller → Frontend

Controllers must never directly communicate with repositories for business operations.

### Recommended Package Structure

```text
src/main/java/com/ems/
│
├── EmsApplication.java
│
├── config/
│   ├── SecurityConfig.java
│   ├── CorsConfig.java
│   ├── JwtConfig.java
│   └── SwaggerConfig.java
│
├── security/
│   ├── JwtAuthenticationFilter.java
│   ├── JwtService.java
│   ├── CustomUserDetailsService.java
│   └── AuthEntryPoint.java
│
├── common/
│   ├── response/
│   │   ├── ApiResponse.java
│   │   └── PageResponse.java
│   │
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java
│   │   ├── ResourceNotFoundException.java
│   │   ├── BusinessException.java
│   │   ├── ConflictException.java
│   │   └── UnauthorizedOperationException.java
│   │
│   └── util/
│
├── auth/
│   ├── controller/
│   ├── service/
│   ├── dto/
│   └── repository/
│
├── user/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│
├── employee/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   ├── dto/
│   └── mapper/
│
├── department/
│
├── designation/
│
├── attendance/
│
├── payroll/
│
├── dashboard/
│
├── document/
│
└── audit/
```

Each module should have its own Controller, Service, Repository, Entity, DTO, and Mapper wherever applicable.

---

## 4. Coding Standards

Follow these rules throughout the project:

1. Use DTOs for all API requests and responses.
2. Never expose JPA entities directly.
3. Keep business logic inside service classes.
4. Keep controllers simple.
5. Use constructor-based dependency injection.
6. Use `@Transactional` for operations involving multiple database changes.
7. Use meaningful class, method, and variable names.
8. Follow REST API naming conventions.
9. Use enums for fixed values and statuses.
10. Implement pagination for listing APIs.
11. Validate all incoming requests.
12. Use BigDecimal for monetary calculations.
13. Use proper database relationships and constraints.
14. Avoid duplicate code.
15. Create reusable utility and response classes.
16. Never hardcode secrets.
17. Never expose passwords or password hashes.
18. Use Flyway for database migrations.
19. Use UTC for stored timestamps and configure the organization's timezone separately.
20. Write unit and integration tests.

---

# 5. Standard API Response Structure

This is one of the most important requirements.

Every API must follow a consistent response structure.

The frontend should receive meaningful messages from the backend.

### Successful Response

```json
{
  "success": true,
  "message": "Employee created successfully.",
  "data": {
    "id": 101,
    "employeeCode": "EMP-00101",
    "fullName": "Aarav Sharma"
  },
  "timestamp": "2026-12-31T08:30:00Z",
  "path": "/api/v1/employees"
}
```

### Error Response

```json
{
  "success": false,
  "message": "Employee details could not be found.",
  "data": null,
  "timestamp": "2026-12-31T08:30:00Z",
  "path": "/api/v1/employees/101"
}
```

### Validation Error Response

```json
{
  "success": false,
  "message": "Please correct the highlighted fields.",
  "data": null,
  "errors": {
    "email": "Please enter a valid email address.",
    "phone": "Phone number is required."
  },
  "timestamp": "2026-12-31T08:30:00Z",
  "path": "/api/v1/employees"
}
```

### Server Error Response

```json
{
  "success": false,
  "message": "Something went wrong. Please try again later.",
  "data": null,
  "timestamp": "2026-12-31T08:30:00Z",
  "path": "/api/v1/employees"
}
```

### Required Implementation

Create a reusable generic class:

`ApiResponse<T>`

Fields:

- success
- message
- data
- timestamp
- path
- errors (optional)

Create reusable methods for success and error responses.

Use appropriate HTTP status codes.

| Status Code | Purpose |
|---|---|
| 200 | Success |
| 201 | Resource created |
| 400 | Validation error |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Resource not found |
| 409 | Duplicate or conflicting operation |
| 500 | Internal server error |

Do not return HTTP 200 for failed operations.

---

# 6. Backend Error Handling

Implement a centralized exception-handling mechanism using:

`@RestControllerAdvice`

Create a `GlobalExceptionHandler` class.

Handle:

- MethodArgumentNotValidException
- ConstraintViolationException
- DataIntegrityViolationException
- ResourceNotFoundException
- BusinessException
- AccessDeniedException
- AuthenticationException
- HttpMessageNotReadableException
- MethodArgumentTypeMismatchException
- Unexpected Exception

### Strict Error Handling Rules

1. Never return raw database errors to the frontend.
2. Never expose SQL queries.
3. Never expose PostgreSQL constraint names.
4. Never expose Hibernate exceptions.
5. Never expose Java stack traces.
6. Never expose internal server configuration.
7. Log technical errors on the backend.
8. Return friendly messages to the frontend.
9. Handle known business exceptions separately.
10. Use a generic message for unexpected errors.

### Example

Database error:

```text
duplicate key value violates unique constraint
```

Frontend response:

```json
{
  "success": false,
  "message": "An account with this email address already exists.",
  "data": null
}
```

Never send the original database message.

### Standard Messages

| Situation | Message |
|---|---|
| Login failed | Email or password is incorrect. |
| Account inactive | Your account is inactive. Please contact the administrator. |
| Token expired | Your session has expired. Please log in again. |
| Employee not found | Employee details could not be found. |
| Duplicate email | An account with this email address already exists. |
| Employee created | Employee created successfully. |
| Employee updated | Employee details updated successfully. |
| Employee deleted | Employee deleted successfully. |
| Check-in successful | You have checked in successfully. |
| Already checked in | You have already checked in for today. |
| Check-out successful | You have checked out successfully. |
| Already checked out | You have already checked out for today. |
| Invalid checkout | You cannot check out because no check-in record was found. |
| Document uploaded | Document uploaded successfully. |
| Invalid document | This file type is not supported. |
| Payroll fetched | Payroll details fetched successfully. |
| Unauthorized | You do not have permission to perform this action. |
| Unexpected error | Something went wrong. Please try again later. |

Use the same generic login error for unknown email and incorrect password to avoid exposing account existence.

---

# 7. User Roles and Permissions

The application has four user roles:

1. ADMIN
2. MANAGER
3. EMPLOYEE
4. ASSOCIATE

Implement role-based authorization using Spring Security.

### Role Responsibilities

**ADMIN**
- Complete system access.
- Create and manage employees.
- Create and manage users.
- Assign roles.
- Manage departments.
- Manage designations.
- View organization attendance.
- Manage payroll.
- View dashboard statistics.
- Manage employee documents.
- Manage system settings.

**MANAGER**
- View assigned team members.
- View team attendance.
- View permitted employee profiles.
- Manage permitted team information.
- View team dashboard.
- Approve assigned requests if the workflow is configured.

**EMPLOYEE**
- View own profile.
- Update permitted personal information.
- View own attendance.
- Check in and check out.
- View own payroll.
- Upload permitted documents.
- View employee directory fields allowed by policy.

**ASSOCIATE**
- View own profile.
- View own attendance.
- Check in and check out.
- View own payroll if enabled.
- Upload permitted documents.
- Access permitted employee directory fields.

### Authorization Rules

- Only ADMIN can assign roles.
- Employees cannot access another employee's private profile.
- Managers can only access their assigned team.
- Employees cannot view other employees' salary information.
- Associates cannot access administrative modules.
- Never trust the role or user ID sent by the frontend.
- Always identify the authenticated user from the security context.
- Enforce permissions on backend endpoints and inside service methods where necessary.

---

# 8. Authentication Module

Implement secure authentication using JWT.

### Required Features

- Login
- Register/Create User
- Logout
- Get Current User
- Refresh Token
- Change Password
- Forgot Password
- Reset Password

### API Endpoints

| Method | Endpoint |
|---|---|
| POST | /api/v1/auth/login |
| POST | /api/v1/auth/register |
| POST | /api/v1/auth/logout |
| POST | /api/v1/auth/refresh |
| GET | /api/v1/auth/me |
| PATCH | /api/v1/auth/change-password |
| POST | /api/v1/auth/forgot-password |
| POST | /api/v1/auth/reset-password |

Implement password hashing using BCrypt or Argon2.

Never store plain-text passwords.

Never allow users to select ADMIN or MANAGER during public registration.

If public signup is enabled, create accounts with a restricted default role and an appropriate pending or inactive status until approved.

Implement refresh-token expiration and revocation if refresh tokens are used.

Store JWT secrets in environment variables.

---

# 9. User and Employee Management

Keep User and Employee as separate entities.

### User Entity

Fields:

- id
- email
- passwordHash
- role
- status
- employeeId
- createdAt
- updatedAt
- lastLoginAt

User status:

- ACTIVE
- INACTIVE
- PENDING
- LOCKED

### Employee Entity

Fields:

- id
- employeeCode
- firstName
- middleName
- lastName
- workEmail
- phone
- dateOfBirth
- dateOfJoining
- employmentStatus
- profilePhotoUrl
- departmentId
- designationId
- managerId
- createdAt
- updatedAt

Employment status:

- ACTIVE
- ON_LEAVE
- RESIGNED
- TERMINATED

### Employee APIs

| Method | Endpoint |
|---|---|
| POST | /api/v1/employees |
| GET | /api/v1/employees |
| GET | /api/v1/employees/{id} |
| PUT | /api/v1/employees/{id} |
| PATCH | /api/v1/employees/{id}/status |
| GET | /api/v1/employees/me |
| GET | /api/v1/employees/directory |

### Employee Listing

Support:

- Pagination
- Search
- Department filter
- Designation filter
- Employee status filter
- Manager filter
- Sorting

Example:

`GET /api/v1/employees?page=0&size=10&search=aarav&departmentId=1`

Do not return sensitive personal information in directory responses.

---

# 10. Employee Profile Module

The profile should have the following sections:

1. Personal Details
2. Education
3. Documents
4. Experiences
5. Designation
6. Department

Each section should have separate APIs.

## 10.1 Personal Details

Fields:

- First name
- Middle name
- Last name
- Preferred name
- Personal email
- Work email
- Phone
- Date of birth
- Address
- Emergency contact

Apply proper privacy restrictions.

## 10.2 Education

Create an `EmployeeEducation` entity.

Fields:

- id
- employeeId
- institution
- qualification
- fieldOfStudy
- startDate
- endDate
- grade
- description

APIs:

- GET /api/v1/employees/{employeeId}/education
- POST /api/v1/employees/{employeeId}/education
- PUT /api/v1/education/{id}
- DELETE /api/v1/education/{id}

## 10.3 Experience

Create an `EmployeeExperience` entity.

Fields:

- id
- employeeId
- companyName
- jobTitle
- employmentType
- startDate
- endDate
- description

APIs:

- GET /api/v1/employees/{employeeId}/experiences
- POST /api/v1/employees/{employeeId}/experiences
- PUT /api/v1/experiences/{id}
- DELETE /api/v1/experiences/{id}

## 10.4 Documents

Create an `EmployeeDocument` entity.

Fields:

- id
- employeeId
- documentType
- originalFileName
- storageKey
- contentType
- fileSize
- uploadedBy
- uploadedAt
- verificationStatus
- remarks

Document verification status:

- PENDING
- VERIFIED
- REJECTED

APIs:

- POST /api/v1/employees/{employeeId}/documents
- GET /api/v1/employees/{employeeId}/documents
- GET /api/v1/documents/{id}/download
- PATCH /api/v1/documents/{id}/verification
- DELETE /api/v1/documents/{id}

Store document files in private file/object storage. Keep document metadata in PostgreSQL.

Validate file size, extension, MIME type, and content. Authorize every download.

## 10.5 Department

Create a `Department` entity.

Fields:

- id
- name
- description
- status
- createdAt
- updatedAt

APIs:

- POST /api/v1/departments
- GET /api/v1/departments
- GET /api/v1/departments/{id}
- PUT /api/v1/departments/{id}
- PATCH /api/v1/departments/{id}/status

## 10.6 Designation

Create a `Designation` entity.

Fields:

- id
- name
- description
- status
- createdAt
- updatedAt

APIs:

- POST /api/v1/designations
- GET /api/v1/designations
- GET /api/v1/designations/{id}
- PUT /api/v1/designations/{id}
- PATCH /api/v1/designations/{id}/status

Only authorized administrators should manage departments and designations.

Do not hard-delete master records that are already assigned to employees.

---

# 11. Attendance Module

Implement complete employee attendance functionality.

### Attendance Entity

Fields:

- id
- employeeId
- attendanceDate
- checkInAt
- checkOutAt
- workDurationMinutes
- status
- remarks
- createdAt
- updatedAt

Attendance status:

- PRESENT
- HALF_DAY
- ABSENT
- ON_LEAVE
- HOLIDAY

### Attendance APIs

| Method | Endpoint |
|---|---|
| POST | /api/v1/attendance/check-in |
| POST | /api/v1/attendance/check-out |
| GET | /api/v1/attendance/me |
| GET | /api/v1/attendance/me/today |
| GET | /api/v1/attendance |
| GET | /api/v1/attendance/{id} |
| PATCH | /api/v1/attendance/{id}/correction |

### Check-In Rules

- Get the employee ID from the authenticated user.
- Generate check-in time on the backend.
- Do not accept employee ID or check-in time as trusted frontend values.
- Prevent duplicate check-ins for the same work date.
- Return a meaningful error if the employee has already checked in.
- Store attendance in the database.

### Check-Out Rules

- Verify that a check-in record exists.
- Prevent duplicate check-outs.
- Generate checkout time on the backend.
- Checkout time must be later than check-in time.
- Calculate total working duration on the backend.
- Prevent employees from modifying attendance timestamps directly.

Create a unique database constraint for employee ID and attendance date if the business rule allows only one attendance record per workday.

Configure the organization's timezone and workday boundary explicitly.

---

# 12. Payroll Module

Implement secure payroll management.

### Payroll Entities

Create:

1. PayrollPeriod
2. EmployeePayroll

### PayrollPeriod Fields

- id
- name
- startDate
- endDate
- status

Status:

- DRAFT
- PROCESSING
- APPROVED
- PAID
- CANCELLED

### EmployeePayroll Fields

- id
- employeeId
- payrollPeriodId
- basicSalary
- allowances
- deductions
- grossSalary
- netSalary
- currency
- status
- processedAt
- paidAt
- createdAt
- updatedAt

### Payroll APIs

| Method | Endpoint |
|---|---|
| GET | /api/v1/payroll/me |
| GET | /api/v1/payroll/me/{id} |
| GET | /api/v1/payroll |
| GET | /api/v1/payroll/periods |
| POST | /api/v1/payroll/periods |
| GET | /api/v1/payroll/periods/{id} |
| POST | /api/v1/payroll/periods/{id}/process |
| POST | /api/v1/payroll/{id}/approve |
| POST | /api/v1/payroll/{id}/mark-paid |

### Payroll Rules

- Only authorized administrators or payroll staff can process payroll.
- Employees can view only their own payslips.
- Use BigDecimal for all financial calculations.
- Prevent duplicate payroll records for an employee and period.
- Record who processed and approved payroll.
- Do not expose salary information in employee directory APIs.
- Implement salary calculation only after the organization's rules are confirmed.

Do not invent tax, overtime, deduction, or statutory calculation rules.

---

# 13. Dashboard Module

Create role-based dashboard APIs.

Endpoint:

`GET /api/v1/dashboard/summary`

### Admin Dashboard

Show:

- Total employees
- Active employees
- Total departments
- Total designations
- Present employees today
- Absent employees today
- Pending approvals
- Other configured organization metrics

### Manager Dashboard

Show:

- Assigned team members
- Team attendance
- Team statistics
- Pending team approvals

### Employee Dashboard

Show:

- Personal attendance
- Today's check-in/check-out
- Attendance summary
- Profile completion
- Own payroll information where permitted

### Associate Dashboard

Show personal information and permitted attendance and profile statistics.

All dashboard calculations must be performed by backend services.

Do not send all database records to the frontend for calculating dashboard statistics.

---

# 14. Database Design

Use PostgreSQL.

Suggested main tables:

1. users
2. employees
3. departments
4. designations
5. employee_education
6. employee_experiences
7. employee_documents
8. attendance
9. payroll_periods
10. employee_payroll
11. audit_logs

### Relationships

- One User can be linked to one Employee.
- One Department can have many Employees.
- One Designation can have many Employees.
- One Employee can have many Education records.
- One Employee can have many Experience records.
- One Employee can have many Documents.
- One Employee can have many Attendance records.
- One Employee can have many Payroll records.
- One Employee can report to another Employee as Manager.

### Database Rules

- Add primary keys.
- Add foreign keys.
- Add unique constraints.
- Add indexes.
- Use appropriate nullable and non-nullable columns.
- Prevent duplicate employee codes.
- Prevent duplicate user emails.
- Prevent duplicate employee attendance for a work date.
- Prevent duplicate employee payroll for a payroll period.

Use Flyway migration files.

Never use Hibernate `ddl-auto=update` in production.

---

# 15. CORS Configuration

The backend must allow the deployed frontend.

Frontend origin:

`https://ems-frontend-hmrs.vercel.app`

Configure CORS in Spring Security.

Allow:

- GET
- POST
- PUT
- PATCH
- DELETE
- OPTIONS

Allow required headers:

- Authorization
- Content-Type

Do not use wildcard origins in production.

Keep local development origins in a separate development configuration.

Read allowed origins from environment variables.

---

# 16. Environment Configuration

Use `application.yml`.

Example:

```yaml
spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false

  flyway:
    enabled: true

server:
  port: ${PORT:8080}

app:
  frontend-origin: ${FRONTEND_ORIGIN}
  jwt:
    secret: ${JWT_SECRET}
    access-token-expiration: ${JWT_ACCESS_EXPIRATION:3600000}
  timezone: ${APP_TIMEZONE:Asia/Kolkata}
```

### Required Environment Variables

- DB_URL
- DB_USERNAME
- DB_PASSWORD
- JWT_SECRET
- JWT_ACCESS_EXPIRATION
- FRONTEND_ORIGIN
- APP_TIMEZONE
- PORT

Never commit production credentials to GitHub.

---

# 17. Frontend Integration

The frontend is built using React and Tailwind CSS.

Use one centralized Axios API client.

Example frontend environment variable:

```env
VITE_API_BASE_URL=https://your-backend-domain.com/api/v1
```

### Frontend Requirements

- Use the backend API base URL from environment variables.
- Attach authentication tokens using a centralized API client.
- Handle API responses consistently.
- Show backend success messages.
- Show backend error messages.
- Display field-level validation messages.
- Handle expired sessions.
- Handle unauthorized access.
- Handle network errors.
- Show loading states.
- Prevent duplicate submissions.
- Refresh relevant UI data after successful updates.

### Example Axios Error Handling

```javascript
try {
    const response = await api.post("/attendance/check-in");

    toast.success(response.data.message);

} catch (error) {

    const message =
        error.response?.data?.message ||
        "Unable to complete your request. Please try again.";

    toast.error(message);
}
```

**Important:** The frontend must not display raw database errors or technical exception messages.

---

# 18. Audit Logging

Maintain audit logs for sensitive actions.

Track:

- User creation
- Role changes
- Employee creation
- Employee updates
- Department changes
- Designation changes
- Attendance corrections
- Document verification
- Payroll processing
- Payroll approval
- Payroll payment updates

Suggested fields:

- id
- actorUserId
- action
- entityType
- entityId
- occurredAt
- correlationId
- changeSummary

Never log passwords, JWT tokens, reset tokens, or sensitive document contents.

---

# 19. Security Requirements

Implement the following:

1. JWT authentication.
2. Role-based authorization.
3. Employee ownership validation.
4. Manager team-scope validation.
5. Password hashing.
6. Input validation.
7. Secure database access.
8. SQL injection protection.
9. Secure file uploads.
10. Secure document downloads.
11. HTTPS in production.
12. CORS restrictions.
13. Login rate limiting.
14. Proper session/token expiration.
15. Secure error handling.
16. Audit logging.
17. Database backups.
18. No sensitive information in API responses.

Never trust frontend-provided user IDs, roles, or employee IDs for authorization.

---

# 20. API Documentation

Integrate Swagger/OpenAPI.

Swagger should document:

- API endpoint
- HTTP method
- Request parameters
- Request body
- Response structure
- HTTP status codes
- Authentication requirements
- Role permissions

Provide example success and error responses for every module.

---

# 21. Testing Requirements

Use JUnit 5, Mockito, and Spring Boot Test.

### Authentication Tests

- Successful login
- Invalid login
- Expired JWT
- Invalid JWT
- Inactive account
- Unauthorized role

### Employee Tests

- Create employee
- Update employee
- Duplicate employee code
- Employee not found
- Unauthorized employee access

### Attendance Tests

- Successful check-in
- Duplicate check-in
- Successful check-out
- Checkout without check-in
- Duplicate check-out
- Invalid checkout time
- Concurrent duplicate requests

### Payroll Tests

- Create payroll period
- Process payroll
- Duplicate payroll
- Employee accessing another employee's payroll
- Invalid payroll status transition

### Exception Handling Tests

- Validation errors
- Database constraint errors
- Resource not found
- Unauthorized access
- Unexpected exceptions

Verify that no raw database exception is exposed to the frontend.

---

# 22. Development Phases

Develop the backend in the following order.

## Phase 1: Project Setup

- Create Spring Boot project.
- Configure Java 21.
- Configure PostgreSQL.
- Configure Maven dependencies.
- Configure Flyway.
- Configure common API response.
- Configure global exception handling.
- Configure CORS.
- Configure Swagger.

## Phase 2: Authentication

- Create User entity.
- Implement JWT.
- Implement password hashing.
- Implement login.
- Implement registration or controlled user creation.
- Implement current-user API.
- Configure Spring Security.
- Implement roles and permissions.

## Phase 3: Employee Management

- Create Employee entity.
- Create Department entity.
- Create Designation entity.
- Implement employee CRUD.
- Implement employee search.
- Implement pagination.
- Implement employee directory.

## Phase 4: Employee Profile

- Implement personal details.
- Implement education.
- Implement experience.
- Implement documents.
- Implement department assignment.
- Implement designation assignment.

## Phase 5: Attendance

- Implement check-in.
- Implement check-out.
- Implement attendance history.
- Implement today's attendance.
- Implement attendance filters.
- Implement manager/admin attendance access.
- Implement attendance corrections.

## Phase 6: Payroll

- Implement payroll periods.
- Implement employee payroll records.
- Implement payroll processing.
- Implement approval workflow.
- Implement payslip APIs.

## Phase 7: Dashboard

- Implement admin dashboard.
- Implement manager dashboard.
- Implement employee dashboard.
- Implement associate dashboard.

## Phase 8: Production Readiness

- Complete tests.
- Verify all API responses.
- Verify security.
- Configure production environment.
- Configure database backups.
- Deploy backend.
- Connect deployed frontend.
- Test complete application flow.

---

# 23. Definition of Done

A module is complete only when:

- Database entity is created.
- Database migration is available.
- Repository is implemented.
- Service is implemented.
- Controller is implemented.
- Request DTOs are implemented.
- Response DTOs are implemented.
- Validation is implemented.
- Business rules are implemented.
- Authorization is implemented.
- Success messages are implemented.
- Error messages are implemented.
- Global exception handling works.
- Unit tests are written.
- API documentation is updated.
- Frontend integration is tested.

---

# 24. Instructions for AI Coding Agents

Follow these instructions strictly.

1. First inspect the existing backend project before making changes.
2. Understand the current folder structure and dependencies.
3. Do not overwrite existing working code unnecessarily.
4. Follow the architecture described in this document.
5. Use Java 21 and Spring Boot 3.5.x.
6. Use PostgreSQL as the database.
7. Use Spring Security and JWT.
8. Implement all four roles.
9. Use DTOs instead of returning entities.
10. Keep business logic inside service classes.
11. Use repositories only for database operations.
12. Implement centralized exception handling.
13. Return a consistent API response from every endpoint.
14. Never expose raw database messages to the frontend.
15. All success and error messages must come from backend application logic.
16. Enforce role-based access on the backend.
17. Use Flyway for database migrations.
18. Write tests for every module.
19. Maintain clean, readable, reusable code.
20. Do not create unnecessary files or dependencies.
21. Do not invent business rules that have not been specified.
22. Update Swagger documentation.
23. Implement modules phase by phase.
24. After completing each phase, explain what was implemented, which APIs were created, and which tests passed.
25. Do not mark a feature complete until its backend implementation and tests are working.

---

# 25. Business Decisions Requiring Confirmation

Before production, confirm:

- Whether registration is public or admin-controlled.
- Whether new accounts require approval.
- How managers are assigned to employees.
- Which profile fields employees can edit.
- Which directory fields are visible to other employees.
- Organization working days and attendance policies.
- Work shifts, breaks, and late-arrival policies.
- Attendance correction permissions.
- Salary calculation rules.
- Tax and deduction rules.
- Payroll approval workflow.
- Document types and maximum file sizes.
- File storage provider.
- Email provider for password resets and invitations.
- Whether leave management will be added in a future release.

Do not assume or invent these policies.

---

# Final Requirement

Build a complete, secure, maintainable, and production-ready EMS backend that integrates with:

Frontend: https://ems-frontend-hmrs.vercel.app/

The backend must be the single source of truth for application business logic, validation, authorization, and user-facing API messages.

**Most important:** The frontend should display meaningful messages returned by the backend. Database errors and internal technical exceptions must never be exposed directly to users.