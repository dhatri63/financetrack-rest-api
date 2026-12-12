# Security and Submission Notes

## Verified local behavior

- ADMIN authentication returns a signed JWT and permits protected finance APIs; unauthenticated requests get HTTP 401.
- USER cannot access the general customers endpoint (HTTP 403).
- BCrypt password hashing; signed JWT expires after one hour.
- Docker API and PostgreSQL ports bind to 127.0.0.1, not the public network.
- Invalid negative expense was rejected with HTTP 400.
- Docker health and OpenAPI schema requests returned HTTP 200.
- JaCoCo screenshot after security additions showed 79% instructions and 79% branches (December 12, 2026).

## Access policy after December 12 security update

| Caller | Authorization |
|---|---|
| Public | Health, login, registration, Swagger/OpenAPI schema |
| ADMIN | General finance operations, deletion, and staff account creation |
| STAFF | General finance operations except deletion; no admin routes |
| USER | Own `/auth/me` metadata and read-only `/my/profile`, `/my/expenses`, `/my/budgets`, `/my/loans`, `/my/portfolios`; forbidden on general customer/finance operations |

The `/my/` controller resolves customer linkage from the signed JWT identity and application account, rather than using a caller-supplied customer ID. Unit tests cover principal resolution and filtering; repeat real HTTP authorization checks before non-demo deployment.

## Rate limiting and logging

A single-process, in-memory, per-remote-IP fixed-window filter limits login/registration to **10 requests/minute** combined and other `/api/v1/` requests to **120 requests/minute**; beyond the limit it returns HTTP 429 plus `Retry-After`. Logs include HTTP method, matched path template, response status and elapsed milliseconds, not passwords, tokens, bodies, or raw query strings.

**Limitations:** limits reset on container restart, aren't shared across replicas, and use the socket IP. A reverse proxy requires separately reviewed and trusted-client-IP handling. Swagger/UI outside `/api/v1/` is not rate-limited by this filter.

## Known gaps; do not claim production readiness

- Hibernate `spring.jpa.hibernate.ddl-auto=update` still manages schema instead of versioned Flyway/Liquibase migrations.
- Domain controllers mostly call repositories directly; dedicated service layer separation is incomplete.
- No HTTPS deployment or managed persistent secret store; production JWT key rotation and penetration testing remain to be designed.
- Loan updates/deletions do not fully enforce repayment-aware business restrictions.
- No production audit trail or centralized observability/alerting. Logging is lightweight application telemetry.
- Main automated tests are mocked unit tests; comprehensive PostgreSQL integration and load tests remain to be implemented.
- No verified achievement of any specified 200 requests/second or latency target.
- Real stock prices and official bank holiday data are not pulled from live sources.

## Safe GitHub publication

- `.env`, admin passwords, JWT secrets, tokens, ZIP project backups, logs and `target/` must not be committed.
- `.env.example` should contain only fake placeholder values.
- Run `git ls-files -- .env` (should be empty), `git diff --cached --check`, and review `git diff --cached --name-only` before pushing.
- Never upload a complete workstation project ZIP containing `.env`.
- This codebase is an internship/demo backend, not a live banking or investment service.
