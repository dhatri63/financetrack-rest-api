# FinanceTrack Architecture

## Component overview

```text
                   PowerShell / Postman / Swagger UI
                               |
                     HTTP 127.0.0.1:8080
                               |
                    Spring Security JWT filter
                        /       |      \
         Public health/auth   ADMIN/STAFF  USER `/my/*` read-only
                               |
                Spring MVC REST Controllers
                  /      |      |      \
              Customer Loan Expense Budget Portfolio
                     |      |      |      |
                  Spring Data JPA repositories
                               |
                  PostgreSQL 17 (Docker)
                               |
                     Persistent volume
```

The Docker deployment uses a multi-stage Java 21 build, an unprivileged runtime user, and Docker Compose service dependency on PostgreSQL health. Container-local database connection is `db:5432`; HTTP and database ports are bound to `127.0.0.1` on the host.

## Domain relationships

- `Customer` is the parent record for `Expense`, `Budget`, `Loan`, and `PortfolioHolding`.
- `LoanRepayment` belongs to `Loan`.
- `AppUser` stores credentials and role, with a customer reference for registered USER accounts.
- Budget spending is **calculated** from Expense totals for the same customer/category/month, rather than stored as a duplicate amount.

## Request flow

1. Spring Security validates the signed JWT and obtains role authorities from the `roles` claim.
2. Authorization rules allow public authentication/documentation, restrict general financial endpoints to STAFF/ADMIN, DELETE to ADMIN, and own-data read-only `/my/*` to USER.
3. Controllers validate request DTOs (`@Valid`) and check referenced entities.
4. Repository interfaces issue JPA queries and persist data to PostgreSQL.
5. `GlobalExceptionHandler` standardizes selected validation and domain errors as HTTP responses.

## Business rules

- Loans: monthly fixed-interest-rate EMI; interest rate 0 uses principal divided by term.
- Scheduled EMI due dates are shifted past weekends and caller-supplied holidays.
- Repayments: duplicate installment number per loan is rejected when creating a repayment.
- Budgets: `YearMonth` range and expense category determine spending; computed remaining balance can be negative.
- Portfolio: explicit decimal arithmetic; unit normalization `1 LAKH = 100,000 INR`; proportional stock splits adjust quantity and unit price.

## Architectural tradeoffs / future work

The current implementation uses REST controllers with repository access; dedicated service layers and DTO mapping classes would improve separation of concerns as features expand. Schema management still uses Hibernate `ddl-auto=update` rather than versioned migrations. USER has owner-linked read-only `/my/*` endpoints; write access is still restricted to ADMIN/STAFF. An in-memory per-IP request limiter and structured HTTP logs are included, but production usage would require distributed limits, HTTPS, durable secret storage, audit logs, integration testing and a clear policy for changing loan terms after repayments. There is no automated external market-data ingestion or official holiday calendar.
