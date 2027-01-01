# EMS Backend

Spring Boot backend for the EMS project, built with Maven. PostgreSQL stores
authentication accounts, Flyway manages schema migrations, and passwords are
BCrypt-hashed. Authentication supports JWT bearer tokens and CSRF-protected browser sessions.

## Requirements

- Java 21 or newer
- Maven 3.6.3 or newer
- PostgreSQL 15 or newer

## Run

Ensure a PostgreSQL database named `ems` exists (create it if needed with
`createdb ems`). Set
`DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` if the database connection differs
from the local defaults. For example:

```sh
export DB_URL=jdbc:postgresql://localhost:5432/ems
export DB_USERNAME=your_postgres_role
export DB_PASSWORD=your_local_password
mvn spring-boot:run
```

From this directory, run `mvn spring-boot:run`. Flyway applies migrations
automatically at startup; the API starts at `http://localhost:8080`.

Swagger UI is available at `http://localhost:8080/swagger-ui/index.html`, and
the OpenAPI document is at `http://localhost:8080/v3/api-docs`. For POST
requests in Swagger UI, first call `GET /api/auth/csrf`, then click **Authorize**
and enter the `data.token` value from the response. Login rotates the token, so
fetch and authorize a fresh token after login. The browser sends the session
cookie automatically for authenticated endpoints.

API responses use a shared envelope containing `success`, `message`, `data`,
`timestamp`, and `path`. Validation responses also include an `errors` object.
See [docs/FRONTEND_INTEGRATION.md](docs/FRONTEND_INTEGRATION.md) for
request/response examples, session and CSRF handling, access rules, and the
complete frontend endpoint reference.

Migration scripts are in `src/main/resources/db/migration`. Do not edit a
migration after it has been applied; add a new versioned migration instead.

## Authentication API

- `GET /api/auth/csrf` returns the CSRF token required for state-changing requests.
- `POST /api/auth/login` accepts `{ "email", "password", "rememberMe" }` and
  creates an authenticated session. When `rememberMe` is true, the session
  inactivity timeout is extended to 14 days.
- `GET /api/auth/me` returns the current account.
- `POST /api/auth/logout` ends the current session.

Public signup is disabled. Administrators provision accounts with
`POST /api/v1/users`, after creating and linking the employee record. Existing
accounts are migrated as active `EMPLOYEE` users. To bootstrap the first
administrator, promote an existing account directly in PostgreSQL, then log in
again:

```sql
UPDATE ems_users
SET role = 'ADMIN', updated_at = CURRENT_TIMESTAMP
WHERE email = 'existing-user@example.com';
```

## Employee and Profile APIs

All `/api/v1/**` endpoints require an authenticated session. Only `ADMIN`
users can create or change employees, departments, designations, and user
accounts. Employees can update their own personal contact details, education,
and experience; managers can read professional profiles only for their
assigned direct reports. Directory responses omit personal contact details.

- Departments: `POST/GET /api/v1/departments`, `GET/PUT /api/v1/departments/{id}`,
  `PATCH /api/v1/departments/{id}/status?status=INACTIVE`
- Designations: `POST/GET /api/v1/designations`, `GET/PUT /api/v1/designations/{id}`,
  `PATCH /api/v1/designations/{id}/status?status=INACTIVE`
- Employees: `POST/GET /api/v1/employees`, `GET /api/v1/employees/directory`,
  `GET /api/v1/employees/me`, `GET/PUT /api/v1/employees/{id}`,
  `PATCH /api/v1/employees/{id}/status?status=ON_LEAVE`
- Accounts: admin-only `POST /api/v1/users`, `GET /api/v1/users/{id}`,
  `PATCH /api/v1/users/{id}/role`, and `PATCH /api/v1/users/{id}/status`
- Personal profile: `GET/PUT /api/v1/employees/{id}/profile/personal`
- Education: `GET/POST /api/v1/employees/{id}/education`,
  `PUT/DELETE /api/v1/education/{id}`
- Experience: `GET/POST /api/v1/employees/{id}/experiences`,
  `PUT/DELETE /api/v1/experiences/{id}`
- Documents: `POST/GET /api/v1/employees/{id}/documents`,
  `GET /api/v1/documents/{id}/download`,
  `PATCH /api/v1/documents/{id}/verification`,
  `DELETE /api/v1/documents/{id}`

Employee list endpoints support pagination and search/filter parameters. Create
the department and designation before assigning them to an employee. Employee
accounts are linked by `employeeId` when an administrator provisions the user.
Document uploads accept PDF, JPEG, and PNG files up to 10 MB. Files are stored
in a private local folder, checked against their extension, MIME type, and
content signature, and are never served from a public static directory.
Document storage is disabled by default. To enable it for local development,
set `EMS_DOCUMENTS_ENABLED=true`; optionally set
`EMS_DOCUMENT_STORAGE_PATH` to an appropriate private directory. Do not enable
this filesystem backend in production: production document storage remains
deferred until persistent private storage is configured.

## Dashboard API

- `GET /api/dashboard` returns dashboard summary cards (`stats`), recent
  activity (`activities`), and the signed-in account (`profile`). The backend calculates these from PostgreSQL and limits results by role.
  The same response is available at `GET /api/v1/dashboard/summary`.

## Versioned APIs and deployment

See [the frontend guide](docs/FRONTEND_INTEGRATION.md) for token authentication,
employee profiles, attendance, payroll, notifications, leave and audit routes.

Use Java 21 and PostgreSQL. Flyway applies migrations on startup. Before a
staging upgrade, take a database snapshot and verify a restore into a separate
database. Never point automated tests at a shared database. They delete fixtures.

- Set `SPRING_PROFILES_ACTIVE=prod` for hosted environments and supply
  `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `EMS_FRONTEND_ORIGIN` and a random
  `JWT_SECRET` of at least 32 bytes unique to that environment. The Render
  blueprint requests a generated secret. Local development without a secret
  generates a temporary key, so access tokens expire on restart.
- Defaults in milliseconds are `JWT_ACCESS_EXPIRATION=900000` and
  `JWT_REFRESH_EXPIRATION=604800000`. Refresh rotates both tokens while
  preserving the original session deadline. Use HTTPS at the ingress.
- `APP_TIMEZONE=Asia/Kolkata` and `WORKDAY_START=00:00` define the workday.
  Store instants in UTC. A workday has one check-in and one check-out.
- `EMS_AUTH_REQUESTS_PER_MINUTE=60` limits login and refresh per remote address
  per instance. Configure a trusted ingress rate limit for multi-instance deployments.
- Hosted configuration disables Swagger and requires secure session cookies.
  Keep documents disabled until private persistent storage is mounted.
  Configure encrypted scheduled backups and restore tests with the database
  provider before production use.

Configure a production PostgreSQL database and credentials through environment
variables before deploying. Existing local H2 accounts are not copied into
PostgreSQL automatically.

Run the tests with:

```sh
mvn test
```

## CI/CD

GitHub Actions runs `mvn verify` on pull requests and pushes targeting `dev`
or `main`. Render deploys the `dev` branch to staging and `main` to production
after the branch's GitHub checks pass.

To set up deployments, create a Render Blueprint from this repository and use
the root `render.yaml`. For each service, provide `DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`, and `EMS_FRONTEND_ORIGIN` in Render. Use a separate PostgreSQL
database for staging and production; `DB_URL` must be a JDBC URL such as
`jdbc:postgresql://host:5432/ems`. Render supplies the `PORT` environment
variable, which the application uses automatically.

Both services use Render's free plan and may sleep when idle, so requests can
have a cold start.
