# FinanceTrack REST API

A Java 21 / Spring Boot 4.2 backend for managing customers, loans and repayments, expenses, monthly budgets, and investment holdings. The application exposes versioned REST APIs, PostgreSQL persistence, JWT-based authentication, search and pagination, Swagger/OpenAPI documentation, automated tests, and a two-service Docker Compose setup.

> **Scope:** Internship demonstration / local development. This repository is **not production-ready**: write-enabled customer self-service operations, distributed/persistent rate limiting, HTTPS/reverse-proxy deployment, migrations, operational monitoring, and hardened secret management remain future improvements. Do not deploy publicly with real financial data.

## Implemented features

- **Customers:** Create, list (pagination), read, update, delete.
- **Expenses:** CRUD with positive-amount validation, date and category, optional customer filtering, pagination.
- **Budgets:** CRUD by customer/category/month (`YYYY-MM`); monthly spending, remaining amount and exceeded status calculated from expenses.
- **Loans:** CRUD, monthly fixed-rate EMI calculation, configurable tenure and interest rate, pagination.
- **Repayments:** Record/list/read/update/delete loan installments; prevent duplicate installment numbers when recording.
- **EMI schedule:** Shift due dates falling on Saturdays, Sundays or explicitly provided holidays to the next business day.
- **Portfolios:** CRUD, invested amount normalization (`INR`, `RUPEES`, `LAKH`, `LAKHS`), holding summary and share-split adjustment.
- **Authentication:** Registration, BCrypt password hashing, JWT login (one-hour access token), roles `ADMIN`, `STAFF`, `USER`; admin creates staff accounts.
- **API quality:** Bean Validation, centralized handling of validation, conflict and `ResponseStatusException` errors, paginated listings, Swagger UI and OpenAPI JSON.
- **Search:** Customer name/email/city search and portfolio-symbol search, with pagination and optional customer filtering.
- **Owner-scoped USER data:** Read-only `/api/v1/my/profile`, `/expenses`, `/budgets`, `/loans`, and `/portfolios` from the authenticated account; no caller-selected customer ID.
- **API security monitoring:** Single-instance per-IP fixed-window rate limiting (10 auth requests/minute and 120 other API requests/minute) and structured low-sensitivity HTTP logs.
- **Delivery:** Maven, JUnit 5/Mockito and MockMvc/H2 integration tests, JaCoCo coverage reporting, multi-stage Dockerfile, Docker Compose with a PostgreSQL 17 volume, and a reproducible k6 benchmark.

## Tech stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2.0; Spring Web MVC; Spring Data JPA |
| Database | PostgreSQL 17 |
| Security | Spring Security, OAuth2 Resource Server JWT, BCrypt |
| Documentation | springdoc-openapi / Swagger UI |
| Tests | JUnit 5, Mockito, MockMvc, H2 (test only), Maven Surefire, JaCoCo |
| Load testing | Grafana k6 (via Docker) |
| Packaging | Maven, Docker multi-stage build, Docker Compose |

## Quick start: complete Docker stack (recommended)

Prerequisites: Docker Desktop / Docker Engine with Compose, a terminal, and this source repository.

**1. Set database variables:** Copy `.env.example` to `.env`, then replace the placeholder password with a strong local password. `.env` is excluded from version control.

**2. Provide admin credentials and a JWT signing key in the same PowerShell terminal used to start Compose:**

```powershell
$env:FINANCETRACK_ADMIN_EMAIL = 'admin@financetrack.local'
$env:FINANCETRACK_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Enter bootstrap admin password (12+ chars)' -AsSecureString)).Password
$bytes = New-Object byte[] 32
([System.Security.Cryptography.RandomNumberGenerator]::Create()).GetBytes($bytes)
$env:FINANCETRACK_JWT_SECRET = [Convert]::ToBase64String($bytes)
```

Use a securely saved JWT key for consistent restarts. The one above generates a fresh local-development secret; generating a new one invalidates previously issued tokens. The bootstrap admin is created **only if the email does not already exist**. Changing `FINANCETRACK_ADMIN_PASSWORD` afterward does **not** reset an existing admin account.

**3. Start the full stack:**

```powershell
docker compose -f compose.full.yaml up --build -d
docker compose -f compose.full.yaml ps
```

Both containers should run, and the database should report healthy. The full stack publishes ports **only on 127.0.0.1**.

**4. Verify:**

```powershell
curl.exe -i http://localhost:8080/api/v1/health
curl.exe -i http://localhost:8080/v3/api-docs
```

When the API is running locally, open **Swagger UI** at `http://localhost:8080/swagger-ui/index.html` to see API routes and request schemas. This local address will not open when Docker and the backend are stopped. To call financial endpoints, authenticate with `POST /api/v1/auth/login`, then use the returned `accessToken` as a Bearer token.

```powershell
# Show backend logs
docker compose -f compose.full.yaml logs --tail=80 api
# Stop without deleting data
docker compose -f compose.full.yaml down
```

**Do not use `docker compose down -v`** unless you intentionally want to remove persisted PostgreSQL data.

### Alternative: local Java process and Docker database

Install JDK 21. Start the database using `docker compose up -d`; configure the same admin and JWT environment variables in the terminal running Spring Boot, and start:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=Asia/Kolkata"
```

Use only one backend at a time because both Docker and the local Java process try to bind port 8080.

## API reference

Root prefix: `/api/v1`. Full request/response models and parameters are available via Swagger. This table summarizes the routes.

| Area | Method(s) | Path |
|---|---|---|
| Health | GET | `/health` |
| Authentication | POST | `/auth/register`, `/auth/login` |
| Account | GET | `/auth/me` |
| Admin | POST | `/admin/staff` |
| Customers | GET, POST | `/customers` |
| Customers | GET, PUT, DELETE | `/customers/{id}` |
| Expenses | GET, POST | `/expenses` |
| Expenses | GET, PUT, DELETE | `/expenses/{id}` |
| Budgets | GET, POST | `/budgets` |
| Budgets | GET, PUT, DELETE | `/budgets/{id}` |
| Budget reporting | GET | `/budgets/{id}/summary` |
| Loans | GET, POST | `/loans` |
| Loans | GET, PUT, DELETE | `/loans/{id}` |
| EMI calendar | GET | `/loans/{id}/emi-schedule` |
| Repayments | GET, POST | `/loans/{loanId}/repayments` |
| Repayments | GET, PUT, DELETE | `/loans/{loanId}/repayments/{repaymentId}` |
| Portfolios | GET, POST | `/portfolios` |
| Portfolios | GET, PUT, DELETE | `/portfolios/{id}` |
| Portfolio reporting | GET | `/portfolios/summary` |
| Stock split | PATCH | `/portfolios/{id}/split` |
| Customer search | GET | `/search/customers?q=...` |
| Portfolio search | GET | `/search/portfolios?symbol=...` |

List endpoints support `page` and `size` where implemented, plus optional `customerId` filters on several collections. For request examples, use the Postman collection in `postman/FinanceTrack.postman_collection.json`. The endpoint overview and authentication instructions are included in this README.

## USER self-service routes (read-only)

After `POST /api/v1/auth/register` or `/api/v1/auth/login`, a USER may call the following routes with their own JWT: `GET /api/v1/my/profile`, `/api/v1/my/expenses`, `/api/v1/my/budgets`, `/api/v1/my/loans`, and `/api/v1/my/portfolios` (list routes support `page`/`size`). These do not accept a `customerId`; the customer's identity comes from the signed token and stored account association. `ADMIN`/`STAFF` permissions are unchanged. 

## Authorization matrix

| User type | Allowed actions |
|---|---|
| Public | Health, login, registration and OpenAPI/Swagger documentation |
| ADMIN | Financial API operations including DELETE, and staff creation |
| STAFF | Financial APIs except DELETE; no access to admin routes |
| USER | Own `/auth/me` metadata and read-only `/my/profile`, `/my/expenses`, `/my/budgets`, `/my/loans`, `/my/portfolios`; cannot access general ADMIN/STAFF finance APIs |

USER `/my/*` endpoints derive the linked customer from the verified JWT subject and database, and never accept a customer ID from the caller. Regular finance APIs remain ADMIN/STAFF-only. USER write operations and production-grade multi-tenant verification are not implemented.

## Automated tests and coverage

The most recent verified run (December 12, 2026) completed **124 tests in 16 test classes**, with **0 failures, 0 errors and 0 skipped**. The suite includes **12 MockMvc HTTP integration tests** against a disposable H2 test database, as well as controller, security and business-rule tests. Production persistence remains PostgreSQL.

Run all tests:

```powershell
.\mvnw.cmd clean test
```

Generate the JaCoCo HTML report:

```powershell
.\mvnw.cmd clean org.jacoco:jacoco-maven-plugin:0.8.16:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.16:report
start .\target\site\jacoco\index.html
```

| JaCoCo metric | Verified result | Assignment target |
|---|---:|---:|
| Instruction coverage | **87%** | ≥75% |
| Branch coverage | **81%** | ≥75% |

These are local test results, not a guarantee of production behavior. Additional Docker runtime tests verified representative `200`, `400`, `401`, `403`, `404` and `429` responses.

## Performance test (local benchmark)

A reproducible **k6 constant-arrival-rate** test targets authenticated `GET /api/v1/budgets?page=0&size=10` at **200 requests per second for 30 seconds**. It uses a **local-only temporary rate-limit override**, because the normal 120 requests/minute/IP limit would otherwise reject the load.

| Metric | Observed result |
|---|---:|
| HTTP requests | **6,000** |
| Actual throughput | **199.984 requests/second** |
| HTTP failures | **0%** |
| Dropped iterations | **0** |
| Average response time | **13.32 ms** |
| 95th-percentile response time | **32.79 ms** |
| Maximum response time | **460.31 ms** |

All **configured thresholds** passed (including p95 below 300 ms). The maximum was above 300 ms, so the result **does not establish a per-request maximum below 300 ms**. This is a local benchmark, not a production performance guarantee.

Run using Docker and the scripts in `scripts/performance/`:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\performance\bench.ps1 -Mode start
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\performance\bench.ps1 -Mode run
# ALWAYS restore the normal security configuration after testing
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\performance\bench.ps1 -Mode restore
```

Saved result file: `reports/performance/k6-budgets-summary.json`. **Do not expose the benchmark-only override on a public server.**

## Data model and business rules

- A **customer** is associated with expenses, monthly budgets, loans, and portfolio holdings.
- A **loan** has repayment records linked by loan ID and installment number.
- PostgreSQL contains the verified demo expenses, budgets, loans, repayments, an illustrative stock split, an Infosys historical price record and FY2024/FY2025 company financial records. The last checks were performed against the live local PostgreSQL container.
- Monetary calculations use `BigDecimal`; `LAKH` and `LAKHS` amounts are normalized into INR on portfolio creation/update.
- A 2-for-1 stock split doubles quantity and halves unit price while preserving the total value and invested amount, subject to rounding.
- EMI dates skip weekends and additional dates supplied as `holidays` query parameters. This is not a comprehensive public-holiday calendar.
- The investment current price is supplied by the API client; **there is no live market-data feed**.

## Application architecture

```text
HTTP client (Postman / Swagger UI)
            |
Security filter chain (JWT + role authorization)
            |
REST controllers --> Service classes (business rules)
                          |
                 Spring Data JPA repositories
                          |
                    PostgreSQL database
```

Controllers expose HTTP endpoints; **11 service classes** contain business logic and coordinate persistence; repositories handle database access. Security and request logging operate around the request path. The H2 database is used only for integration tests. The architecture and API are designed for an internship backend, not a production finance platform.

## Project layout

```text
src/main/java/com/financetrack/
  customer/  expense/  budget/  loan/  portfolio/
  security/  exception/  config/  my/  search/
  # Controllers, services, repositories and domain models
src/test/java/com/financetrack/
  FinanceApiHttpIntegrationTest.java   # 12 HTTP-level tests
Dockerfile
compose.yaml          # Database-only for local Java development
compose.full.yaml     # Full API + database
compose.benchmark.yaml # Local-only load-test override
.env.example          # Safe example values; .env must remain private
postman/              # Sample API requests
scripts/              # Seed scripts and performance benchmark
reports/performance/   # Measured k6 summary
```

## Operational and security notes

- PostgreSQL data persists in the named `finance_postgres_data` volume.
- Passwords are hashed with BCrypt; tokens are HS256-signed and expire after one hour.
- Do not commit `.env`, admin credentials, JWT signing secrets, generated local databases, `target/`, or test tokens.
- Schema changes currently rely on `spring.jpa.hibernate.ddl-auto=update`; **versioned Flyway/Liquibase migrations are not yet included**.
- In-memory per-instance IP rate limiting is implemented, but production-grade distributed limits, trusted-proxy handling, secrets management, and HTTPS/reverse proxy are **not implemented**.
- Changing/deleting loans with existing repayments may need stricter business validations.
- Global error handling addresses selected known exceptions. Structured HTTP request logs are present; operational tracing, audit-event logs, and unexpected-error handling still need hardening.

The architecture diagram, API route overview, authorization matrix, and security limitations are documented directly in the sections above. No separate notes are required to follow this README.

## Repository and supporting materials

Project repository: **https://github.com/dhatri63/financetrack-rest-api**.

Supporting files in the repository include the Postman collection (`postman/FinanceTrack.postman_collection.json`), Docker configurations (`Dockerfile`, `compose.full.yaml`, `compose.benchmark.yaml`), the k6 scenario (`scripts/performance/budgets.k6.js`), and the measured results (`reports/performance/k6-budgets-summary.json`). The architecture and security explanations are already included in this README. Keep local `.env` files, passwords and JWT signing secrets untracked.

## Future improvements

Write-enabled USER self-service endpoints, distributed rate limiting, versioned database migrations, safe generic 500-error handling, advanced operational observability, audit trails, stricter loan/repayment mutation policies, integration tests with containerized PostgreSQL, and broader production-style load testing.
