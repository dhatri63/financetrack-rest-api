# FinanceTrack API Guide

Base URL: `http://localhost:8080/api/v1` (local Docker deployment). Documentation: `http://localhost:8080/swagger-ui/index.html`.

## 1. Authenticate as ADMIN

```http
POST /api/v1/auth/login
Content-Type: application/json

{"email":"admin@financetrack.local","password":"YOUR_EXISTING_ADMIN_PASSWORD"}
```

The response contains `tokenType`, `accessToken`, `expiresInSeconds` and `role`. Copy the `accessToken` into Swagger **Authorize**, or pass `Authorization: Bearer <token>` when using an HTTP client. **Never commit actual passwords or tokens.**

## 2. Example customer

```http
POST /api/v1/customers
Authorization: Bearer <token>
Content-Type: application/json

{"name":"Sample Customer","email":"sample.customer@example.test","city":"Delhi"}
```

Subsequent requests refer to the created numeric customer `id`.

## 3. Example expense / monthly budget

```http
POST /api/v1/expenses
Authorization: Bearer <token>
Content-Type: application/json

{"customerId":1,"category":"Groceries","amount":2000,"expenseDate":"2026-12-11"}
```

```http
POST /api/v1/budgets
Authorization: Bearer <token>
Content-Type: application/json

{"customerId":1,"category":"Groceries","month":"2026-12","limitAmount":10000}
```

`GET /api/v1/budgets/{id}/summary` returns the month budget, matching spent amount, remaining amount, and a boolean `exceeded`.

## 4. Example loan and holiday-adjusted EMI schedule

```http
POST /api/v1/loans
Authorization: Bearer <token>
Content-Type: application/json

{"customerId":1,"principalAmount":120000,"annualInterestRate":12,"tenureMonths":12,"firstEmiDate":"2027-01-10"}
```

```http
GET /api/v1/loans/1/emi-schedule?holidays=2027-01-11
Authorization: Bearer <token>
```

A Sunday first due date followed by an explicitly provided Monday holiday moves the first due date to Tuesday. This is only an example; do not assume ID 1 exists in every database.

```http
POST /api/v1/loans/1/repayments
Authorization: Bearer <token>
Content-Type: application/json

{"installmentNumber":1,"amountPaid":10661.85,"paymentDate":"2027-01-12"}
```

## 5. Example portfolio with lakh normalization and stock split

```http
POST /api/v1/portfolios
Authorization: Bearer <token>
Content-Type: application/json

{"customerId":1,"symbol":"TEST","quantity":10,"investedAmount":1,"amountUnit":"LAKH","currentPrice":12000}
```

The invested amount `1 LAKH` becomes INR 100,000. At INR 12,000/share, the market value for 10 shares is INR 120,000, yielding INR 20,000 unrealized profit/loss.

```http
PATCH /api/v1/portfolios/1/split
Authorization: Bearer <token>
Content-Type: application/json

{"newShares":2,"oldShares":1}
```

A 2-for-1 split doubles quantity and halves current price, without changing total value (subject to rounding).

## Pagination and validation

Where available: `?page=0&size=10`; several endpoints also accept `customerId` to filter. Invalid requests can return `400`; missing resources `404`; data conflicts `409`; unauthenticated requests `401`; authenticated but unauthorized requests `403`. General finance endpoints require ADMIN or STAFF role; DELETE is ADMIN-only. USER-owned read-only resources are available separately at `/api/v1/my/` with an authenticated USER token.

## Postman

Import `postman/FinanceTrack.postman_collection.json`. Set `admin_email` and `admin_password` locally in collection variables. Run **Auth / Login** first; the script stores the returned JWT as a session collection variable for subsequent requests. Remove secrets/tokens before exporting or sharing any customized collection.

## USER-owned data (read-only)

A USER can access `GET /api/v1/my/profile`, `/api/v1/my/expenses`, `/api/v1/my/budgets`, `/api/v1/my/loans` and `/api/v1/my/portfolios`, using their own JWT. No `customerId` parameter is accepted on these endpoints; the linked customer is resolved from the authenticated account. Collection routes support `?page=0&size=10`. The general finance API remains ADMIN/STAFF-only.

Login and registration have a shared per-IP rate limit of 10 requests/minute; other `/api/v1/` routes are limited to 120 requests/minute per IP. A limit hit returns `429 Too Many Requests` and `Retry-After`. Limits are in-memory per container, for local development only.
