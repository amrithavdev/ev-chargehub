# EV ChargeHub – Smart EV Charging Station Management System

EV ChargeHub is a smart EV charging station management system. It consists of a TypeScript/Vite frontend, an independent Spring Boot REST backend and a MySQL relational database. A Node.js notification worker is planned but not yet implemented.

> **Status legend**
> ✅ Implemented and verified · ⏳ Pending approval/verification · 🗓️ Planned · 💡 Future enhancement

---

## 1. Project Overview

### Problem context

EV drivers need a reliable way to find charging stations and chargers that match their connector type and budget. Operators need a central system to manage stations, chargers, bookings, charging sessions and service issues. EV ChargeHub addresses this by providing a REST API over a relational data model, with a web frontend as its user interface.

This summary describes the intended problem domain. It is not a formal requirements statement.

### Objectives

- Provide a REST backend for station, charger, booking and session data.
- Provide a web frontend for station discovery.
- Persist data in a relational MySQL schema whose structure is validated, never modified, by the application.
- Provide a notification mechanism, intended to simulate delivery through console logs.

### Feature status

| Feature | Status |
|---|---|
| Station discovery API (paginated listing with filters) | ✅ Implemented and verified |
| Station details with associated chargers API | ✅ Implemented and verified |
| MySQL schema (8 tables) | ✅ Verified against `database/schema/V1__init.sql` |
| Frontend station discovery integration | ⏳ Not yet approved or verified |
| Node.js notification worker | 🗓️ Planned, not implemented |
| Booking, charging session, service ticket, user and vehicle APIs | 💡 Future enhancement (tables exist; APIs not implemented) |
| Authentication and authorization | 💡 Future enhancement |

---

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript, TypeScript, Vite (no React or Angular) |
| Backend | Java 21, Spring Boot 4.2.1, Spring Data JPA, Hibernate |
| Database | MySQL 8.4.13 (InnoDB, `utf8mb4_0900_ai_ci`) |
| Build tool | Maven |
| Notification service | Node.js (🗓️ planned, not implemented) |

---

## 3. System Architecture

```text
  ┌────────────────────┐   integration: ⏳ not yet approved or verified
  │  Frontend          │ - - - - - - - - - - - - - - - ┐
  │  Vite + TypeScript │                               ▼
  └────────────────────┘                  ┌─────────────────────────┐        ┌───────────────────┐
                                          │  Spring Boot REST       │  JPA/  │  MySQL 8.4.13     │
                                          │  backend  ✅            │ Hiber- │  8 tables  ✅     │
                                          │  /api/v1/stations...    │ ─nate─►│  schema validated │
                                          └─────────────────────────┘        └───────────────────┘

  ┌────────────────────────────────────┐
  │  Node.js notification worker  🗓️    │   Directory exists but is empty.
  │  (independent service, planned)    │   No integration is defined or implemented.
  └────────────────────────────────────┘
```

Solid arrows are implemented and verified. The dashed line is not yet approved or verified. The notification worker is a planned, independent service with no connection to the other components today.

### Component responsibilities

| Component | Responsibility | Status |
|---|---|---|
| `frontend/` | Web user interface built with Vite and TypeScript | Station discovery integration ⏳ not yet approved or verified |
| `backend-spring/` | Independent Spring Boot REST application; business logic and persistence via Spring Data JPA | ✅ Station discovery implemented and verified |
| `database/` | SQL schema script for the MySQL database | ✅ Verified against the live schema |
| `notification-node/` | Intended to deliver simulated notifications through console logs | 🗓️ Planned; directory is empty |
| `docs/` | Project documentation | Contents not described here |

### Backend design

The station discovery backend uses a **Controller → Service → Repository** structure. Filtering is built with Spring Data JPA Specifications. Price and power values use `BigDecimal`.

---

## 4. Repository Structure

```text
ev-chargehub/
├── frontend/             # Vite + TypeScript web client
├── backend-spring/       # Spring Boot REST backend (Maven project)
├── database/             # SQL scripts (schema/V1__init.sql)
├── notification-node/    # Planned Node.js notification worker (currently empty)
├── docs/                 # Project documentation
├── .gitignore
└── README.md
```

At the last recorded inspection, the Git repository was initialized on the `main` branch with no commits. Project files were untracked at that time. This is a historical repository status and should be updated after the first commit.

---

## 5. Database

- **Database name:** `ev_chargehub`
- **Engine:** MySQL 8.4.13
- **Storage engine and collation:** InnoDB, `utf8mb4_0900_ai_ci`
- **Schema script:** `database/schema/V1__init.sql`
- **Tables (8):** `users`, `vehicles`, `stations`, `chargers`, `bookings`, `charging_sessions`, `service_tickets`, `notifications`

### Verified state

- All eight actual table definitions match `database/schema/V1__init.sql`.
- All eight tables contained zero records at the last inspection.
- No Flyway or Liquibase dependency exists in the inspected `pom.xml`.
- No table matching `%history%` was found during the database inspection.

### Schema management model

Hibernate runs with `ddl-auto: validate`. On startup, it checks the mapped entities against the existing database schema. It does not create or update tables.

The `V1__init.sql` script is not automatically executed by Spring Boot under the inspected configuration. No migration framework is currently configured.

Do not change `ddl-auto` to `update`, `create` or `create-drop`.

### Setup procedure

Keep these four activities separate.

**1. Initial database creation and schema application (new environments only).**

The `V1__init.sql` script creates the `ev_chargehub` database and selects it using `USE ev_chargehub;`. Therefore, a separate database creation command is not required before applying the script.

From the project root, apply the script once:

```bash
mysql -u <admin_user> -p < database/schema/V1__init.sql
```

Replace `<admin_user>` with your own MySQL administrative username.

Do not rerun this initial schema script against an existing database containing the EV ChargeHub tables. Rerunning it can produce table-already-exists errors. It is not an update or migration script.

**2. Inspecting an existing database.**

Use read-only statements to confirm the state of an existing database:

```sql
USE ev_chargehub;

SHOW TABLES;

SHOW CREATE TABLE stations;
```

**3. Application database account.**

Create and use a dedicated database account for the backend rather than an administrative account. Grant only the privileges required by the application.

**4. Future schema modifications.**

Make changes through new, reviewed SQL scripts under `database/`, and keep the entities and schema in step. With `validate`, a mismatch prevents the application from starting. Adopting a migration tool is a possible future improvement. None is configured today.

---

## 6. Backend Setup

`backend-spring/` is a Maven-based Spring Boot project.

### Prerequisites

- Java 21 JDK
- Maven
- MySQL 8.4.13
- The EV ChargeHub database schema applied
- A dedicated application database account

### Environment variables

The backend requires these environment variables:

| Variable | Purpose |
|---|---|
| `DB_URL` | MySQL JDBC connection URL |
| `DB_USERNAME` | Application database username |
| `DB_PASSWORD` | Application database password |

Example local connection settings:

```text
DB_URL=jdbc:mysql://127.0.0.1:3306/ev_chargehub
DB_USERNAME=ev_chargehub_app
DB_PASSWORD=<your-local-password>
```

Do not commit actual credentials or paste passwords into documentation.

Spring Boot does not automatically load `.env` files. These variables must be available in the process environment or configured in the IDE run configuration.

### Build and run (Windows PowerShell)

From the project root:

```powershell
Set-Location ".\backend-spring"

$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/ev_chargehub"
$env:DB_USERNAME = "ev_chargehub_app"

$securePassword = Read-Host "Enter DB password" -AsSecureString
$bstr = [IntPtr]::Zero

try {
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
}
finally {
    if ($bstr -ne [IntPtr]::Zero) {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }

    if ($null -ne $securePassword) {
        $securePassword.Dispose()
    }
}

mvn clean verify
mvn spring-boot:run
```

The environment variables apply to the current PowerShell session and are inherited by processes started from it. The password must be available to the Spring Boot process at runtime. Do not commit it or write it into a tracked file.

### Application health check

The backend runs on port `8080` during the verified local setup.

Endpoint:

```http
GET http://localhost:8080/api/v1/health
```

Example verified response:

```json
{
  "status": "UP",
  "application": "EV ChargeHub"
}
```

**Important:** This endpoint reports application health. It does not independently confirm database connectivity.

---

## 7. Frontend Setup

`frontend/` is a Vite and TypeScript application using HTML, CSS and JavaScript. It does not use React or Angular.

### Prerequisites

- Node.js
- npm

### Install dependencies and start the development server

From the project root:

```powershell
Set-Location ".\frontend"

npm install
npm run dev
```

Open the local URL printed by Vite. The previously observed development server address was:

```text
http://localhost:5173
```

### Backend integration

Frontend station discovery integration has not yet been approved or verified. The frontend should not currently be treated as fully connected to the backend.

The frontend and backend use different local origins during development. Any required backend CORS configuration must be verified before browser-based integration testing.

A production build command and production deployment procedure are not documented here because they have not been independently verified.

---

## 8. Environment Configuration and Security

Backend configuration lives in:

```text
backend-spring/src/main/resources/application.yml
```

The Hibernate setting is:

```yaml
ddl-auto: validate
```

### Security precautions

- Never commit credentials.
- Never write passwords in documentation, scripts or issue trackers.
- Use a dedicated database account for the application with only the privileges it needs, not an administrative account.
- Verify that `application.yml` contains no real credentials before committing.
- Supply secrets through environment variables or an untracked local configuration file.
- Keep local database files out of Git.
- Use placeholder values only in committed environment templates.
- If credentials are ever committed, rotate them and remove them from Git history.

### What the current `.gitignore` protects

| Pattern | Purpose |
|---|---|
| `.env`, `.env.*` (except `!.env.example`) | Local environment files; `.env.example` stays trackable as a placeholder template |
| `/database/mysql-data/`, `*.pid`, `*.err` | Local MySQL data and process files |
| `/backend-spring/target/`, `*.class` | Java/Maven build output |
| `node_modules/`, `dist/`, `build/` | Dependencies and build output |
| `*.log`, `npm-debug.log*` | Log files |
| `.vscode/`, `.idea/` | IDE settings |
| `.DS_Store`, `Thumbs.db`, `desktop.ini` | Operating-system files |

**Limitation:** The current rules do not ignore Spring configuration override files, such as a local profile file under `backend-spring/src/main/resources/`. If you create such a file, add an explicit ignore rule for it before committing.

---

## 9. API Documentation

The following two station discovery endpoints are implemented and verified. The health endpoint is documented in the backend setup section.

Authentication requirements are not documented.

### `GET /api/v1/stations`

Paginated station discovery.

| Parameter | Description |
|---|---|
| `city` | Filter by city |
| `connectorType` | Filter by charger connector type |
| `status` | Filter by status |
| `minPrice` | Minimum price filter |
| `maxPrice` | Maximum price filter |
| `page` | Page number (default `0`) |
| `size` | Page size (default `20`, maximum `100`) |
| `sort` | Sort field; allowed values are `name`, `city` and `createdAt` only |

Behaviour:

- Filtering uses Spring Data JPA Specifications.
- When connector and price filters are combined, they must match the **same charger**.
- Sorting is restricted to `name`, `city` and `createdAt`.
- An empty page is a valid result. At the last verification, the database held no station records, so the listing returned an empty page. This is not an API failure.

### `GET /api/v1/stations/{id}/chargers`

Returns the station details and its associated chargers for the station with the given `id`.

Request and response bodies, example JSON and HTTP status codes beyond those verified are not documented here.

### `GET /api/v1/health`

Application health check.

Returns the application status. The verified response was `UP`. This endpoint does not independently establish database connectivity.

---

## 10. Notification Worker — 🗓️ Planned, Not Implemented

`notification-node/` exists but is **empty**. It contains no source files and no `package.json`.

Intended design:

- An independent Node.js service, separate from the Spring Boot backend.
- Notification delivery simulated through **console logs**.
- No real email gateway in the intended scope.

How the worker will receive events or read data has not been defined. No installation or execution instructions are provided because no implementation exists.

---

## 11. Testing and Verification

The following results come from the previous verification run. They are not continuous-integration output.

| Check | Result |
|---|---|
| Backend test suite | 22 of 22 tests passed |
| Application health endpoint | Returned `UP` |
| `GET /api/v1/stations` | Returned an empty page because the database held no station records at that time |
| Database schema | All eight table definitions match `database/schema/V1__init.sql` |
| Database records | All eight tables contained zero records at the last inspection |

The backend verification included service, controller and repository integration tests.

Commands to rerun the tests are:

```powershell
Set-Location ".\backend-spring"
mvn clean verify
```

No frontend test results, coverage figures or performance measurements are documented for this project.

---

## 12. Scope and Limitations

- The station discovery backend exposes two verified read endpoints; the application health endpoint was also verified.
- Frontend integration with the backend has not been approved or verified.
- The notification worker is not implemented. Notifications are intended to be simulated through logs only.
- All eight database tables contained no records during the last database inspection.
- No migration framework is configured. Schema changes are manual SQL changes validated by Hibernate at startup.
- No authentication, booking workflow, service-ticket workflow or user/vehicle API is documented.
- The repository had no Git commits at the last recorded inspection, and nothing was published or deployed at that time.

---

## 13. Future Enhancements

These items are candidates, not commitments. None is implemented.

- 💡 Frontend integration with the station discovery endpoints
- 💡 APIs for users, vehicles, bookings, charging sessions and service tickets
- 💡 Authentication and authorization
- 💡 Node.js notification worker with log-based delivery (🗓️ planned)
- 💡 A schema migration tool
- 💡 A documented frontend production build and deployment procedure
- 💡 Documented API examples and response schemas
- 💡 Continuous integration and automated verification