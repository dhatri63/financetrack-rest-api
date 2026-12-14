# FinanceTrack — Final Requirements Tracker

**Review date:** 14 December 2026  
**Scope:** Internship REST API assignment; status reflects verified local tests, Docker checks and the committed project.  
**Project:** [financetrack-rest-api](https://github.com/dhatri63/financetrack-rest-api)

| # | Assignment requirement | Status | Verification / qualification |
|---|---|---|---|
| 1 | Secure personal expense and monthly budget tracker REST API | **Complete** | Expense and budget operations run successfully through the Dockerized API. |
| 2 | Customers, loans and portfolios; seed data from repayments, stock prices and financial statements; handle irregular EMI dates, rupees/lakhs and stock splits | **Complete** | Live PostgreSQL checks confirmed demo customers, expenses, budgets, loans, repayments, an illustrative split-adjusted holding, an Infosys price observation and FY2024/FY2025 company-financial records. Holiday/weekend EMI and amount-conversion rules are implemented and tested. |
| 3 | Database schema; at least 15 CRUD/search/filter/pagination endpoints; OpenAPI/Swagger | **Complete** | More than 15 endpoints implemented (46 HTTP mappings in the reviewed source); search, filters, pagination and working Swagger/OpenAPI routes. |
| 4 | Controller → Service → Repository architecture | **Complete** | Controllers use the service layer; 11 service classes were verified. Docker runtime tests passed after the refactor. |
| 5 | JWT authentication, ADMIN/STAFF/USER permissions, input validation, centralized error handling and structured logs | **Complete for assignment baseline** | Role and ownership restrictions, 400/401/403/404 responses and method/route/status/duration logging verified. Expected exceptions are handled centrally; a generic fallback for unexpected HTTP 500 errors is a remaining hardening opportunity. |
| 6 | Happy-path and failure-path unit/API tests; Docker Compose with database | **Complete** | 124 passing tests across 16 classes, including 12 HTTP integration tests with isolated H2; Dockerized PostgreSQL and API validated separately. |
| 7 | Rate limiting and protection against common OWASP API risks | **Complete for local demonstration** | Default 10 auth and 120 general requests/min/IP; live 429 with `Retry-After: 60`; JWT authorization, input validation and protective HTTP headers verified. This is not a production penetration-test certification. |
| 8 | Redis caching and k6/JMeter load testing (stretch) | **k6 complete; Redis optional/not implemented** | Reproducible Docker-based k6 test and saved metrics are included. Redis is a stretch feature and was intentionally omitted. |
| 9 | ≥75% coverage, controlled error responses and 200 requests/sec with response times below 300 ms | **Coverage and configured p95 benchmark passed; qualification noted** | 87% instruction and 81% branch coverage. At ~199.98 req/s for 30 seconds, 6,000 of 6,000 requests returned HTTP 200, with 0 dropped iterations and p95 of 32.79 ms. Maximum observed response was 460.31 ms, so a strict *every-request* <300 ms condition has **not** been demonstrated. Unexpected HTTP 500 fallback hardening remains advisable. |
| 10 | GitHub URL, OpenAPI, Postman, tests/results, Docker and README/architecture deliverables | **Repository materials ready; final portal submission pending** | Public GitHub repository includes README, Docker configuration, Postman collection, k6 script/result, docs and passing Java CI. Swagger/OpenAPI is available at runtime. If a downloadable OpenAPI JSON file is explicitly required, export it before submission; separate Word report and portal description are prepared outside GitHub. |
| 11 | Explain database schema and security decisions | **Documented** | Architecture, security notes, API guide and Word project report explain relationships, monetary precision, JWT roles, ownership checks and security trade-offs. |

## Evidence snapshot

- **Tests:** 124 passed; 0 failed, errored or skipped.
- **JaCoCo:** 87% instruction coverage; 81% branch coverage.
- **Performance:** 6,000 authenticated budget GET requests in 30 seconds; 199.98 req/s; 0 failures; p95 32.79 ms; maximum 460.31 ms.
- **Rate limiting:** Default rate-limit setting restored after the benchmark; HTTP 429 and `Retry-After` verified.
- **Database:** Live PostgreSQL sample records, including financial-source examples, verified.

## Remaining submission activities (not application features)

1. Confirm the Word report opens correctly on the recipient's Microsoft Word installation.
2. Provide the 200+ word portal description and public GitHub URL.
3. Attach/export OpenAPI and test evidence if the portal explicitly requests individual files.

**Scope note:** FinanceTrack is an educational backend demonstration, not a production banking service. Optional future improvements include Redis, schema migrations, safe fallback handling for unexpected 500 errors, HTTPS/secret management and distributed rate limiting.
