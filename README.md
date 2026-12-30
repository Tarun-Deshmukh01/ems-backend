# EMS Backend

Spring Boot backend for the EMS project, built with Maven. PostgreSQL stores
authentication accounts, Flyway manages schema migrations, and passwords are
BCrypt-hashed. Authentication uses server-side sessions and CSRF-protected requests.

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

Migration scripts are in `src/main/resources/db/migration`. Do not edit a
migration after it has been applied; add a new versioned migration instead.

## Authentication API

- `GET /api/auth/csrf` returns the CSRF token required for state-changing requests.
- `POST /api/auth/signup` accepts `{ "fullName", "email", "password", "termsAccepted" }`
  and creates an account and authenticated session.
- `POST /api/auth/login` accepts `{ "email", "password", "rememberMe" }` and
  creates an authenticated session. When `rememberMe` is true, the session
  inactivity timeout is extended to 14 days.
- `GET /api/auth/me` returns the current account.
- `POST /api/auth/logout` ends the current session.

## Dashboard API

- `GET /api/dashboard` returns dashboard summary cards (`stats`), recent
  activity (`activities`), and the signed-in account (`profile`). Summary and
  activity values are sample data until employee, attendance, and payroll APIs
  are implemented.

API errors return a JSON `message`, and validation errors may also include a
`fieldErrors` object.

Configure a production PostgreSQL database and credentials through environment
variables before deploying. Existing local H2 accounts are not copied into
PostgreSQL automatically.

Run the tests with:

```sh
mvn test
```
