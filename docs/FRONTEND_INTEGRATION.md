# EMS Frontend Integration Guide

This document describes the backend API contract for the frontend.

- Local backend base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Default frontend origin allowed by CORS: `http://localhost:5173`

Set the frontend API base URL per environment. If the frontend uses a
development proxy for `/api`, use the frontend origin as its base; otherwise
call the backend origin directly.

## Authentication, sessions, and CSRF

The existing `/api/auth` client uses a server-side session cookie (`JSESSIONID`). Let the browser manage the cookie. Do not store it in
`localStorage` or send an `Authorization: Bearer` header.

For this session flow, include browser credentials on every request.

- `fetch`: `credentials: "include"`
- Axios: `withCredentials: true`

All `POST`, `PUT`, `PATCH`, and `DELETE` requests require the current CSRF token
in the `X-CSRF-TOKEN` header. This includes login and logout.

### Sign-in sequence

1. `GET /api/auth/csrf`; save `data.token`.
2. `POST /api/auth/login` with the token in `X-CSRF-TOKEN`.
3. Fetch `GET /api/auth/csrf` again and replace the saved token. Login rotates
   the session ID and CSRF token.
4. Send cookies on all requests and the latest CSRF token on each mutation.
5. On `401`, clear frontend user state and return to sign-in.

Example:

```js
const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";
let csrfToken;

async function refreshCsrfToken() {
  const response = await fetch(`${API_BASE_URL}/api/auth/csrf`, {
    credentials: "include",
  });
  const result = await response.json();
  if (!response.ok) throw new Error(result.message);
  csrfToken = result.data.token;
}

async function apiRequest(path, { method = "GET", body } = {}) {
  const headers = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (["POST", "PUT", "PATCH", "DELETE"].includes(method)) {
    if (!csrfToken) await refreshCsrfToken();
    headers["X-CSRF-TOKEN"] = csrfToken;
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    credentials: "include",
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const result = await response.json();
  if (!response.ok) {
    const error = new Error(result.message || "Request failed");
    error.status = response.status;
    error.payload = result;
    throw error;
  }
  return result;
}

async function login(email, password, rememberMe = false) {
  await refreshCsrfToken();
  const result = await apiRequest("/api/auth/login", {
    method: "POST",
    body: { email, password, rememberMe },
  });
  await refreshCsrfToken();
  return result.data;
}
```

The default session timeout is 30 minutes. `rememberMe: true` extends the
inactivity timeout to 14 days. Public signup is disabled; administrators
provision accounts.

### Authentication endpoints

| Method | Path | Access | Result |
|---|---|---|---|
| `GET` | `/api/auth/csrf` | Public | CSRF token in `data.token`. |
| `POST` | `/api/auth/login` | Public + CSRF | Sign in and create a session. |
| `GET` | `/api/auth/me` | Signed-in user | Current account. |
| `POST` | `/api/auth/logout` | Signed-in user + CSRF | Invalidate the session. |

Login request:

```json
{
  "email": "alex@example.com",
  "password": "your-password",
  "rememberMe": false
}
```

The login and `/api/auth/me` `data` object is:

```json
{
  "id": 12,
  "fullName": "Alex Morgan",
  "email": "alex@example.com",
  "role": "EMPLOYEE",
  "employeeId": 34
}
```

Roles: `ADMIN`, `MANAGER`, `EMPLOYEE`, `ASSOCIATE`. `employeeId` may be null.
Use `/api/auth/me` for the signed-in account. `/api/v1/employees/me` is only
for an account linked to an employee record and returns `404` if no employee is
linked (expected for an unlinked administrator).

## Response and error format

JSON APIs return this envelope:

```json
{
  "success": true,
  "message": "Employees fetched successfully.",
  "data": {},
  "timestamp": "2026-12-31T09:00:00Z",
  "path": "/api/v1/employees"
}
```

Field validation failures return HTTP `400` with field messages in `data`. The same map remains available in `errors` for existing clients.

```json
{
  "success": false,
  "message": "Please correct the highlighted fields.",
  "data": { "workEmail": "must be a well-formed email address" },
  "timestamp": "2026-12-31T09:00:00Z",
  "path": "/api/v1/employees",
  "errors": {
    "workEmail": "must be a well-formed email address"
  }
}
```

Unknown routes return `404`, unsupported methods return `405` with an `Allow` header, and unsupported request formats return `415`.

Common statuses:

| Status | Meaning |
|---|---|
| `200` | Successful read, update, delete, or logout. |
| `201` | Resource created. |
| `400` | Invalid request or validation failure. |
| `401` | Not signed in or invalid credentials. |
| `403` | Not authorized or CSRF token rejected. |
| `404` | Resource not found; also returned when `/employees/me` has no linked employee. |
| `409` | Duplicate or conflicting data. |
| `413` | Multipart request exceeds the configured request limit. |
| `503` | Document storage is disabled in this environment. |
| `500` | Unexpected server or local storage failure. |

Date-only fields use `YYYY-MM-DD`; timestamps are ISO-8601.

## Access rules

- Every `/api/v1/**` route requires a signed-in session.
- Only `ADMIN` can manage employees, accounts, departments, designations,
  document verification, and document deletion.
- Employees can read and update their own permitted personal details and
  education/experience records.
- Managers can read education/experience profiles only for their assigned
  direct reports. They cannot update those profile sections.
- Only `ADMIN` or the employee themselves can read full/private employee and
  document data. Directory results omit private contact details.
- Non-admin directory results include only `ACTIVE` and `ON_LEAVE` employees.
  Managers see their direct reports.

## Users and accounts

All routes below require `ADMIN`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/users` | Create account (`201`). |
| `GET` | `/api/v1/users/{id}` | Get account details. |
| `PATCH` | `/api/v1/users/{id}/role` | Change role/employee link. |
| `PATCH` | `/api/v1/users/{id}/status` | Change account status. |

Create account:

```json
{
  "fullName": "Alex Morgan",
  "email": "alex@example.com",
  "password": "StrongPassword1",
  "role": "EMPLOYEE",
  "employeeId": 34
}
```

`fullName` is required (max 120), `email` must be valid, and password must be
8–72 characters and no more than 72 UTF-8 bytes. Non-admin roles require an
active employee link. `ADMIN` accounts cannot be linked to employees. New
accounts are created with status `ACTIVE`.

Change role:

```json
{
  "role": "MANAGER",
  "employeeId": 34
}
```

`employeeId` may be omitted to keep the current link for a non-admin role.
Roles are `ADMIN`, `MANAGER`, `EMPLOYEE`, and `ASSOCIATE`.

Change status:

```json
{
  "status": "INACTIVE"
}
```

Statuses are `ACTIVE`, `INACTIVE`, `PENDING`, and `LOCKED`. An administrator
cannot deactivate their own account, and at least one active administrator
must remain.

Account responses contain `id`, `fullName`, `email`, `role`, `status`,
`employeeId`, `createdAt`, `updatedAt`, and `lastLoginAt`. Password hashes are
never returned.

## Departments and designations

Reads require authentication; mutations require `ADMIN`.

| Method | Path |
|---|---|
| `GET` | `/api/v1/departments` |
| `POST` | `/api/v1/departments` |
| `GET` | `/api/v1/departments/{id}` |
| `PUT` | `/api/v1/departments/{id}` |
| `PATCH` | `/api/v1/departments/{id}/status?status=INACTIVE` |
| `GET` | `/api/v1/designations` |
| `POST` | `/api/v1/designations` |
| `GET` | `/api/v1/designations/{id}` |
| `PUT` | `/api/v1/designations/{id}` |
| `PATCH` | `/api/v1/designations/{id}/status?status=INACTIVE` |

Department and designation create/update body:

```json
{
  "name": "Engineering",
  "description": "Product engineering team"
}
```

`name` is required (max 120 characters); `description` is optional (max 500).
Statuses are `ACTIVE` and `INACTIVE`. Create active departments and
designations before assigning them to employees.

## Employees

### Directory

Both `GET /api/v1/employees` and `GET /api/v1/employees/directory` return the
paginated directory.

| Query parameter | Default | Description |
|---|---:|---|
| `page` | `0` | Zero-based page index. |
| `size` | `10` | Page size from 1 to 100. |
| `search` | — | Employee code or name substring. |
| `departmentId` | — | Department filter. |
| `designationId` | — | Designation filter. |
| `status` | — | `ACTIVE`, `ON_LEAVE`, `RESIGNED`, `TERMINATED`. |
| `managerId` | — | Admin-only manager filter. |
| `sortBy` | `CREATED_AT` | `EMPLOYEE_CODE`, `FIRST_NAME`, `LAST_NAME`, `DATE_OF_JOINING`, `CREATED_AT`. |
| `direction` | `DESC` | `ASC` or `DESC`. |

Example: `GET /api/v1/employees?page=0&size=10&search=alex&departmentId=3`.
Page data contains `content`, `page`, `size`, `totalElements`, `totalPages`,
`first`, and `last`. Directory records contain employee ID/code/name, status,
department, and designation; they intentionally omit private contact data.

### Employee management

| Method | Path | Access |
|---|---|---|
| `POST` | `/api/v1/employees` | `ADMIN`; creates (`201`). |
| `GET` | `/api/v1/employees/me` | Linked user. |
| `GET` | `/api/v1/employees/{id}` | `ADMIN` or owner. |
| `PUT` | `/api/v1/employees/{id}` | `ADMIN`. |
| `PATCH` | `/api/v1/employees/{id}/status?status=ON_LEAVE` | `ADMIN`. |

Employee create/update request:

```json
{
  "employeeCode": "E-0034",
  "firstName": "Alex",
  "middleName": null,
  "lastName": "Morgan",
  "workEmail": "alex.morgan@example.com",
  "personalEmail": "alex@example.com",
  "phone": "+1-555-0100",
  "dateOfBirth": "1994-06-15",
  "dateOfJoining": "2026-01-05",
  "employmentStatus": "ACTIVE",
  "profilePhotoUrl": null,
  "address": "100 Main Street",
  "emergencyContactName": "Jamie Morgan",
  "emergencyContactPhone": "+1-555-0101",
  "departmentId": 3,
  "designationId": 8,
  "managerId": null
}
```

Required: `employeeCode` (max 40), `firstName`/`lastName` (max 120),
`workEmail`, `dateOfJoining`, `employmentStatus`, `departmentId`, and
`designationId`. `dateOfBirth` must be in the past. Department/designation
must be active. A supplied `managerId` must refer to an active employee with an
active `MANAGER` account. Employment statuses are `ACTIVE`, `ON_LEAVE`,
`RESIGNED`, and `TERMINATED`; resignation or termination deactivates the
linked account.

## Employee profile

### Personal details

| Method | Path | Access |
|---|---|---|
| `GET` | `/api/v1/employees/{employeeId}/profile/personal` | `ADMIN` or owner. |
| `PUT` | `/api/v1/employees/{employeeId}/profile/personal` | `ADMIN` or owner. |

The response contains `employeeId`, `firstName`, `middleName`, `lastName`,
`preferredName`, `workEmail`, `personalEmail`, `phone`, `dateOfBirth`,
`address`, `emergencyContactName`, and `emergencyContactPhone`.

Update body:

```json
{
  "preferredName": "Alex",
  "personalEmail": "alex@example.com",
  "phone": "+1-555-0100",
  "address": "100 Main Street",
  "emergencyContactName": "Jamie Morgan",
  "emergencyContactPhone": "+1-555-0101"
}
```

This is a `PUT`; send all editable fields. Omitted/null or blank values are
cleared. Names, work email, and date of birth are read-only in this endpoint;
an administrator can change them through `PUT /api/v1/employees/{id}`.

### Education

| Method | Path | Access |
|---|---|---|
| `GET` | `/api/v1/employees/{employeeId}/education` | `ADMIN`, owner, or assigned manager. |
| `POST` | `/api/v1/employees/{employeeId}/education` | `ADMIN` or owner; creates (`201`). |
| `PUT` | `/api/v1/education/{id}` | `ADMIN` or owner. |
| `DELETE` | `/api/v1/education/{id}` | `ADMIN` or owner. |

Create/update body:

```json
{
  "institution": "State University",
  "qualification": "Bachelor of Science",
  "fieldOfStudy": "Computer Science",
  "startDate": "2012-09-01",
  "endDate": "2016-05-30",
  "grade": "3.8 GPA",
  "description": null
}
```

`institution` (max 200) and `qualification` (max 120) are required.
`endDate` cannot precede `startDate`.

### Experience

| Method | Path | Access |
|---|---|---|
| `GET` | `/api/v1/employees/{employeeId}/experiences` | `ADMIN`, owner, or assigned manager. |
| `POST` | `/api/v1/employees/{employeeId}/experiences` | `ADMIN` or owner; creates (`201`). |
| `PUT` | `/api/v1/experiences/{id}` | `ADMIN` or owner. |
| `DELETE` | `/api/v1/experiences/{id}` | `ADMIN` or owner. |

Create/update body:

```json
{
  "companyName": "Example Corp",
  "jobTitle": "Software Engineer",
  "employmentType": "FULL_TIME",
  "startDate": "2018-06-01",
  "endDate": "2022-08-31",
  "description": "Built internal web applications."
}
```

`companyName` (max 200), `jobTitle` (max 160), and `startDate` are required.
`endDate` cannot precede `startDate`.

### Documents (local development only)

Document storage is disabled unless `EMS_DOCUMENTS_ENABLED=true` is set. This
filesystem backend is for local development only; production storage remains
disabled until persistent private storage is configured. The default private
directory is `${java.io.tmpdir}/ems-private-documents`; override it with
`EMS_DOCUMENT_STORAGE_PATH`.

Uploads accept PDF, JPEG, and PNG, up to 10 MiB (10,485,760 bytes). The backend
checks the extension, MIME type, and file signature. `documentType` is a
required free-form label (max 120 characters); `remarks` is optional (max 1000).
Signature checks are not antivirus scanning; this local filesystem backend is
not approved for production storage.

| Method | Path | Access |
|---|---|---|
| `POST` | `/api/v1/employees/{employeeId}/documents` | `ADMIN` or owner; multipart upload. |
| `GET` | `/api/v1/employees/{employeeId}/documents` | `ADMIN` or owner; metadata list. |
| `GET` | `/api/v1/documents/{id}/download` | `ADMIN` or owner; binary file. |
| `PATCH` | `/api/v1/documents/{id}/verification` | `ADMIN`; update verification. |
| `DELETE` | `/api/v1/documents/{id}` | `ADMIN`. |

For upload, send `multipart/form-data` fields:

- `file`: required file.
- `documentType`: required label.
- `remarks`: optional text.

Example:

```js
const form = new FormData();
form.append("file", fileInput.files[0]);
form.append("documentType", "Identity document");
form.append("remarks", "Uploaded by employee");

const response = await fetch(
  `${API_BASE_URL}/api/v1/employees/${employeeId}/documents`,
  {
    method: "POST",
    credentials: "include",
    headers: { "X-CSRF-TOKEN": csrfToken },
    body: form,
  },
);
const result = await response.json();
```

Do not set the multipart `Content-Type` manually; the browser adds its boundary.
Document metadata includes `id`, `employeeId`, `documentType`,
`originalFileName`, `contentType`, `fileSize`, `uploadedBy`, `uploadedAt`,
`verificationStatus`, and `remarks`. The internal `storageKey` is not returned.
Verification values are `PENDING`, `VERIFIED`, and `REJECTED`.

Verification request:

```json
{
  "verificationStatus": "VERIFIED",
  "remarks": "Reviewed"
}
```

Download responses are binary, not the normal JSON envelope. Use
`response.blob()` in the frontend and save/open the resulting blob. Downloads
are sent as attachments with `Cache-Control: no-store`.

## Dashboard

`GET /api/dashboard` requires authentication and returns `data.stats`,
`data.activities`, and `data.profile`. The versioned alias is `GET /api/v1/dashboard/summary`.
The `admin`, `manager`, `employee` and `associate` routes under `/api/v1/dashboard/`
require the matching role. Only recorded absences count as absent. Accounts
without a linked employee have no personal attendance statistics.

## Suggested initial load

1. Fetch CSRF, sign in, then refresh CSRF.
2. Call `/api/auth/me` to initialize user identity and role.
3. Load departments and designations for employee forms.
4. Use `/api/v1/employees/directory` for employee lists.
5. Load the signed-in employee via `/api/v1/employees/me` only when
   `employeeId` is non-null.
6. On logout, send the current CSRF token; on `401`, clear user state.

## Bearer client

The following routes use the prefix `/api/v1`. Keep the existing browser session
flow separate. For a bearer client, omit cookies and CSRF headers. Never log
tokens or store them in browser local storage.

1. `POST /auth/login` with JSON fields `email` and `password`. Read
   `data.accessToken`, `data.refreshToken`, `data.expiresIn` (seconds) and `data.user`.
2. Send `Authorization: Bearer <accessToken>` for protected requests, including
   `GET /auth/me`. Keep tokens in memory.
3. Use one concurrent `POST /auth/refresh` with JSON field `refreshToken` and
   no Authorization header. Replace both tokens atomically. A second use of
   the old refresh token returns 401. Sign in again if refresh fails.
4. `POST /auth/logout` with the bearer token revokes this token pair.

Only admins provision users and set passwords. `PATCH /users/{id}/password`
accepts a JSON `password` of 8–72 characters, at most 72 UTF-8 bytes.
Existing sessions and tokens become invalid. The admin delivers the password
privately. The API never sends email or echoes the password.

## Employees and profiles

Admins may set optional `code` on departments and designations and `headId`
on departments. DELETE on a catalog record deactivates it and rejects active
assignments. `DELETE /employees/{id}?status=RESIGNED` preserves history.
The other supported separation status is `TERMINATED`.

`GET /profile/me` and `PUT /profile/me` use the personal details format above.
`GET /employees/{id}/profile` observes the same private profile rules.
`GET /profile/documents` lists profile documents, `POST` uploads multipart
content, and `GET /profile/documents/{id}` downloads a file. DELETE remains
admin-only. The document storage flag still applies.

## Attendance

Use `POST /attendance/check-in` and `POST /attendance/check-out` without
a body. Duplicate punches return 409. `GET /attendance/me/today` returns
null data before check-in. `GET /attendance/me/monthly?month=2027-01`
uses the organization calendar. `GET /attendance/me` accepts ISO dates
`start`, `end`, zero-based `page` and `size` from 1 to 100.

Managers are limited to direct reports on `GET /attendance/team` and
`GET /attendance/team/{employeeId}`. Admins may list all attendance or filter
by `/attendance/employee/{employeeId}`. `GET /attendance/{id}` checks ownership,
team membership or admin access. Admins correct existing records with
`PATCH /attendance/{id}/correction` or `PUT /attendance/{id}` using
`checkInAt`, optional `checkOutAt` (ISO instants), `status` and required `remarks`.
A missing checkout leaves the record open. Both times must belong to the same workday.

## Monthly payroll

1. Admin creates a period with `POST /payroll/periods` and `{"month":"2027-01"}`.
   GET the collection or `/payroll/periods/{id}` to retrieve periods.
2. Admin sends `POST /payroll/periods/{id}/process` with
   `{"employeeId":42,"salary":48000.50,"currency":"INR"}`.
   The submitted monthly salary is the full basic, gross and net amount.
   There are no automatic adjustments. Duplicate employee/month pairs return 409.
3. Admin sends `POST /payroll/{id}/approve`, then `POST /payroll/{id}/mark-paid`
   with the payslip ID. Marking paid records a payment and does not move money.
4. Admin reads `GET /payroll`, `/payroll/{id}` or `/payroll/employee/{employeeId}`.
   Linked users read approved and paid slips via `GET /payroll/me`,
   `/payroll/me/history` and `/payroll/me/{id}`. Managers cannot read team pay.

## Leave, announcements and notifications

- `POST /leaves` accepts `leaveType`, `startDate`, `endDate` and `reason`.
  GET `/leaves/me` for personal requests. Managers see assigned reports and
  admins see all requests at `/leaves/team` and `/leaves`.
- `PUT /leaves/{id}/review` accepts `status` of APPROVED or REJECTED and
  optional `comments`. Admins or direct managers review once. There is no
  self-review and no change to balances, attendance or pay.
- Admin `POST /announcements` accepts `title` and `message` for all active users.
  `GET /notifications` lists the current user's inbox. GET `/notifications/unread-count`
  returns a number. PATCH `/notifications/{id}/read` or `/notifications/read-all`.
- Admin `GET /audit-logs?page=0&size=20` returns the latest actions first.
