# FinanceTrack Security and Verification Notes

## Verified local behavior

- JWT login was tested for ADMIN, STAFF and USER roles; protected endpoints reject unauthenticated requests with HTTP 401.
- STAFF can read permitted financial data but cannot delete a customer (HTTP 403).
- USER can view their own `/api/v1/my/profile` and finance data, but cannot access the general customer record of another person (HTTP 403).
- Passwords are hashed using BCrypt; access tokens expire after one hour.
- An invalid expense request returned HTTP 400, and a nonexistent customer returned HTTP 404.
- Local Docker health checks returned HTTP 200; the app served the Swagger/OpenAPI documentation.
- Security response headers included `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` and `Cache-Control: no-store`.
- A normal-config rate-limiter check returned HTTP 429 with `Retry-After: 60` after the configured quota.

## Authorization matrix

| Caller | Authorization |
|---|---|
| Public | Health, login, registration and local Swagger/OpenAPI documentation |
| ADMIN | Financial API operations including deletion, plus staff-account creation |
| STAFF | Financial operations except deletion; no administrative staff creation |
| USER | Account metadata and read-only `/api/v1/my/profile`, `/expenses`, `/budgets`, `/loans` and `/portfolios`, scoped to the linked customer |

USER routes derive customer ownership from the authenticated account and database association, not from a caller-selected `customerId`.

## Rate limiting and logging

The single-instance in-memory IP limiter defaults to **10 authentication requests/minute** and **120 general API requests/minute**. Exceeding the quota returns HTTP 429 and a `Retry-After` header. Structured HTTP logging records method, matched route, HTTP status and duration, without intentionally logging request bodies, JWT tokens or passwords.

The limiter is not distributed, resets on container restart and is based on the connecting IP. Reverse-proxy deployments need separate trusted-client-address handling. A temporary local benchmark override was used to permit the 200 requests/second load test; the default configuration was subsequently restored and verified.

## Automated testing and performance evidence

- **124 automated tests passed**, with zero failures, errors or skips; these include **12 MockMvc/H2 HTTP integration tests**.
- **JaCoCo coverage:** 87% instructions and 81% branches, above the assignment's 75% target.
- **k6 result:** 6,000 requests over 30 seconds at **199.98 requests/second**, with 0 failed HTTP requests, 0 dropped iterations and **p95 latency 32.79 ms**.
- **Maximum observed latency:** 460.31 ms. The benchmark passed its p95 threshold but does not prove every response finished below 300 ms.
- A separate live PostgreSQL verification confirmed demo finance records, an illustrative stock split, an Infosys historical price record and FY2024/FY2025 financial statements.

## Known limitations

- The project is **not production-ready**; HTTPS deployment, managed secret storage, distributed rate limiting, full audit trails and production alerting are not implemented.
- Hibernate `ddl-auto=update` is used in place of versioned schema migrations.
- Centralized error handling covers selected expected cases; a dedicated safe fallback for all unexpected HTTP 500 errors remains future hardening work.
- Loan modifications and deletions could use stronger safeguards after repayment records exist.
- Integration tests use H2; broader repeatable integration tests with PostgreSQL are future work.
- Live market-data ingestion and comprehensive official holiday-calendar integration are not part of the API.

## Safe GitHub publication

- Never commit `.env`, active JWT tokens, real passwords, signing secrets, backup ZIP archives, or local database volumes.
- `.env.example` must contain only non-sensitive placeholders.
- The repository should contain source code, Docker setup, the Postman sample collection, README, and the local benchmark script/result, without secret material.
