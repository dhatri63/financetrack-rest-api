# FinanceTrack Architecture

## Component overview

```text
                     Postman / Swagger UI / HTTP client
                                     |
                          HTTP 127.0.0.1:8080
                                     |
                    Spring Security (JWT + role checks)
                         |                      |
               Public health/auth         ADMIN / STAFF / USER
                                     |
                         Spring MVC REST controllers
                                     |
                             Service layer
                   Business rules and access policies
                                     |
                         Spring Data JPA repositories
                                     |
                           PostgreSQL 17 (Docker)
                                     |
                          Persistent named volume
```

FinanceTrack uses a layered **Controller -> Service -> Repository** structure, with 11 service classes in the verified application. Controllers handle HTTP requests and validation; services coordinate finance calculations, resource checks and persistence; repositories provide Spring Data JPA operations. Authentication, authorization, rate limiting and structured request logging operate across the request flow.

The Docker setup uses a multi-stage Java 21 build, an unprivileged API runtime user and a database-health dependency. The API and database ports are mapped to `127.0.0.1` for local development. The API connects to PostgreSQL over the Compose network at `db:5432`.

## Domain relationships

- `Customer` is the parent for `Expense`, `Budget`, `Loan` and `PortfolioHolding` records.
- `LoanRepayment` belongs to a `Loan` and identifies an installment.
- `AppUser` stores authentication credentials and a role; registered USER accounts are linked to a customer.
- Budget spending is calculated from expense totals for the relevant customer, category and month, rather than saved as a second mutable total.
- Historical stock-price and company-financial records are available as sample financial data for the demonstration.

## Request flow

1. Spring Security verifies JWT authentication and applies route-specific role rules.
2. Controllers parse incoming requests and apply Bean Validation.
3. Services perform business operations, including loan/repayment rules, budgets, stock splits, and customer-linked access checks.
4. Spring Data JPA repositories read and write records in PostgreSQL.
5. Centralized exception handlers translate selected validation, missing-resource and conflict errors into HTTP responses. Structured HTTP logs record method, matched route, status and duration.

## Business rules

- Fixed-rate loan EMI calculations use decimal arithmetic and handle zero interest.
- EMI dates falling on weekends or explicitly supplied holidays shift to the next business day.
- Loan repayments prevent duplicate installment numbers on creation.
- Budget summaries compute monthly spending, remaining amount and exceeded status.
- Portfolio values support rupees-to-INR and lakh-to-INR normalization (`1 lakh = INR 100,000`).
- Proportional stock splits adjust share quantity and per-share price while preserving aggregate value, subject to rounding.
- USER-owned `/api/v1/my/*` endpoints derive the linked customer from the authenticated account, rather than allowing a caller-selected customer ID.

## Tests and observed performance

The verified local run passed **124 tests in 16 classes**, including **12 HTTP integration tests** with an isolated H2 database. JaCoCo reported **87% instruction coverage** and **81% branch coverage**. Separate Docker/PostgreSQL runtime checks confirmed representative API responses and sample financial data.

A local k6 test of authenticated `GET /api/v1/budgets` completed **6,000 requests in 30 seconds** (199.98 requests/second), with **0 failed requests** and **p95 latency of 32.79 ms**. The maximum latency was **460.31 ms**, so this does not demonstrate that every request completed below 300 ms. The standard 120/min/IP limit was temporarily overridden for the isolated benchmark and restored afterward.

## Tradeoffs and future work

The application is a local internship backend demonstration, **not a production banking service**. It currently uses Hibernate `ddl-auto=update` instead of versioned database migrations. A production deployment would require HTTPS, durable secret management, distributed rate limiting, more extensive audit logging, broader PostgreSQL integration coverage and stronger safeguards for changing loans after repayments. Stock data and public holidays are not retrieved automatically from live sources.
