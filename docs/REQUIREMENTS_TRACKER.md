# FinanceTrack requirement tracker

Based on the original 11-point internship assignment. Update this file after verification, never simply after copying code.

| # | Requirement | Status as of 2026-12-12 | Acceptance/evidence |
|---|---|---|---|
| 1 | Secure personal expense/budget tracker REST API | Core working | Docker API health and JWT checks passed |
| 2 | Customers/loans/portfolios; realistic messy financial data | IN PROGRESS | Financial cases implemented; seed demo data and real-source provenance remain |
| 3 | Database schema; >=15 CRUD/search/filter/pagination APIs; OpenAPI | PARTIAL | CRUD/Swagger running; search and endpoint list to audit |
| 4 | Controller/service/repository architecture | NOT MET | Introduce service classes and tests |
| 5 | JWT roles, validation, errors, structured logging | PARTIAL | Basic security passed; verify permissions and structured logs |
| 6 | Unit + HTTP API tests, happy + failure; Docker Compose | PARTIAL | Unit tests and Docker working; HTTP integration tests to verify |
| 7 | Rate limiting, OWASP API controls | PARTIAL | Rate-limit filter added; verify 429 and ownership |
| 8 | Redis + k6/JMeter stretch | OPTIONAL | Defer Redis; benchmarking for point 9 still mandatory |
| 9 | >=75% coverage; no raw server errors; 200 RPS under 300ms | PARTIAL | 79% JaCoCo achieved; error audit and performance target unverified |
| 10 | GitHub, spec, Postman, test report, Docker, README, architecture | SUBMISSION PHASE | Repo pushed and docs present; export and validate artifacts |
| 11 | Explain database design and security choices | SUBMISSION PHASE | Prepare walkthrough and report |

## Order of work

Proceed through 1–9 in original order. A dependency may be implemented alongside its numbered requirement. After functionality is verified, complete 10–11 and portal report (Word and 200+ word submission description). Database migration tooling is a desirable enhancement but not explicitly required in assignment screenshots.
