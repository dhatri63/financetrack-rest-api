# FinanceTrack REST API

A Java 21 / Spring Boot 4.2 backend for managing customers, loans and repayments, expenses, monthly budgets, and investment holdings. The application exposes versioned REST APIs, PostgreSQL persistence, JWT-based authentication, Swagger/OpenAPI documentation, automated tests, and a two-service Docker Compose setup.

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
- **API quality:** Bean Validation, centralized handling of validation, conflict and `ResponseStatusException` errors, paginated listings, Swagger UI.
- **Owner-scoped USER data:** Read-only `/api/v1/my/profile`, `/expenses`, `/budgets`, `/loans`, and `/portfolios` from the authenticated account; no caller-selected customer ID.
- **API security monitoring:** Single-instance per-IP fixed-window rate limiting (10 auth requests/minute and 120 other API requests/minute) and structured low-sensitivity HTTP logs.
- **Delivery:** Maven, JUnit 5/Mockito tests, JaCoCo coverage reporting, multi-stage Dockerfile, Docker Compose with PostgreSQL 17 volume.

## Tech stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2.0; Spring Web MVC; Spring Data JPA |
| Database | PostgreSQL 17 |
| Security | Spring Security, OAuth2 Resource Server JWT, BCrypt |
| Documentation | springdoc-openapi / Swagger UI |
| Tests | JUnit 5, Mockito, Maven Surefire; JaCoCo |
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

Browse the [Swagger UI](http://localhost:8080/swagger-ui/index.html), where API routes and request schemas are documented. To call financial endpoints, authenticate with `POST /api/v1/auth/login`, then use the returned `accessToken` as a Bearer token.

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

List endpoints support `page` and `size` where implemented, plus optional `customerId` filters on several collections. See `docs/API_GUIDE.md` and `postman/FinanceTrack.postman_collection.json` for sample requests.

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

Run all tests:

```powershell
.\mvnw.cmd test
```

Generate an HTML JaCoCo report (without changing the Maven configuration):

```powershell
.\mvnw.cmd org.jacoco:jacoco-maven-plugin:0.8.16:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.16:report
start .\target\site\jacoco\index.html
```

Most recent local JaCoCo screenshot (December 12, 2026, after the security additions): **79% instruction coverage and 79% branch coverage**, exceeding the 75% target. Re-run the report after any source change to keep the claim accurate. These are primarily mocked unit tests, not a substitute for database integration tests.

## Data model and business rules

- A **customer** is associated with expenses, monthly budgets, loans, and portfolio holdings.
- A **loan** has repayment records linked by loan ID and installment number.
- Monetary calculations use `BigDecimal`; `LAKH` and `LAKHS` amounts are normalized into INR on portfolio creation/update.
- A 2-for-1 stock split doubles quantity and halves unit price while preserving the total value and invested amount, subject to rounding.
- EMI dates skip weekends and additional dates supplied as `holidays` query parameters. This is not a comprehensive public-holiday calendar.
- The investment current price is supplied by the API client; **there is no live market-data feed**.

## Project layout

```text
src/main/java/com/financetrack/
  customer/  expense/  budget/  loan/  portfolio/  security/  exception/  config/  my/
src/test/java/com/financetrack/
Dockerfile
compose.yaml          # Database-only for local Java development
compose.full.yaml     # Full API + database
.env.example          # Safe example values; .env must remain private
postman/              # Example API requests
docs/                 # Design, API guide and security limitations
```

## Operational and security notes

- PostgreSQL data persists in the named `finance_postgres_data` volume.
- Passwords are hashed with BCrypt; tokens are HS256-signed and expire after one hour.
- Do not commit `.env`, admin credentials, JWT signing secrets, generated local databases, `target/`, or test tokens.
- Schema changes currently rely on `spring.jpa.hibernate.ddl-auto=update`; **versioned Flyway/Liquibase migrations are not yet included**.
- In-memory per-instance IP rate limiting is implemented, but production-grade distributed limits, trusted-proxy handling, secrets management, and HTTPS/reverse proxy are **not implemented**.
- Changing/deleting loans with existing repayments may need stricter business validations.
- Global error handling addresses selected known exceptions. Structured HTTP request logs are present; operational tracing, audit-event logs, and unexpected-error handling still need hardening.

See [Architecture](docs/ARCHITECTURE.md), [API Guide](docs/API_GUIDE.md), and [Security Notes](docs/SECURITY_NOTES.md).

## GitHub submission

Run `git status --short` before commit. Confirm that **`.env` and secret files are not listed**. Do not upload any full-project ZIP containing `.env`.

```powershell
git init
git add .
git status --short
git commit -m "Build FinanceTrack REST API backend"
git branch -M main
# Create an empty repository in GitHub, then connect it using its actual HTTPS URL:
git remote add origin https://github.com/YOUR_USERNAME/YOUR_REPOSITORY.git
git push -u origin main
```

If the repository already exists or is linked, use its existing remote instead of reinitializing blindly. Make sure `git status --short` and `git status --ignored --short` don't show secrets staged.

## Future improvements

Write-enabled USER self-service endpoints, distributed rate limiting, versioned database migrations, service-layer separation, advanced operational observability, audit trails, stricter loan/repayment mutation policies, integration tests with containerized PostgreSQL, and benchmarked performance.
