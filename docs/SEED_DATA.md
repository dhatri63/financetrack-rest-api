# Point 2 — Financial demonstration dataset

These records are **synthetic and fictional**, created solely for local demonstration.
They are not live stock data, real customers, or actual financial statements.

Included:
- Two demo customers linked to monthly budgets, expenses, and loans.
- One recorded loan repayment and a separate loan with a Sunday EMI date.
- A split-adjusted portfolio holding, `DEMOCO`: before split 20 shares × ₹12,000; after 2-for-1 split 40 × ₹6,000; value unchanged at ₹240,000.
- Mixed amount convention documented: *2 lakh* is stored as `200000.00` INR; the API's amount-unit conversions remain implemented in Java.
- 2027-01-10 is Sunday. Test `/api/v1/loans/{loanId}/emi-schedule?holidays=2027-01-11` to verify shifting to 2027-01-12.

## Import

Start Docker as previously verified. From the `finance-api` project root in PowerShell:

```powershell
# Reads the *names* of the database/user from .env without displaying secrets.
$db = ((Get-Content .env | Where-Object { $_ -match '^POSTGRES_DB=' } | Select-Object -First 1) -replace '^POSTGRES_DB=', '').Trim()
$dbUser = ((Get-Content .env | Where-Object { $_ -match '^POSTGRES_USER=' } | Select-Object -First 1) -replace '^POSTGRES_USER=', '').Trim()
Get-Content -Raw .\scripts\seed-demo.sql | docker compose -f compose.full.yaml exec -T db psql -v ON_ERROR_STOP=1 -U $dbUser -d $db
```

Expected final result: two rows with demo customer IDs. The script is idempotent for the included records and does not modify existing records.

## Verification

1. Use an ADMIN login obtained through `/api/v1/auth/login` to list `/api/v1/customers` and find the two demo customer IDs. Pagination may require `?size=50`.
2. With those IDs, check expenses, budget summaries, loan EMI schedule and portfolio summaries through Swagger or curl using the ADMIN JWT.
3. Test duplicate import; there should still be only two demo customer records and no duplicate demo budgets, expenses, loans, repayments or holdings.

## What this does **not** complete

The original assignment also mentions data derived from stock-price **and company financial-statement records**. These synthetic samples demonstrate tricky representations but do **not** satisfy the real-source provenance component by themselves. For a thorough submission, add a small documented public historical stock-price/statement source and a reproducible import or reference process, without claiming this invented `DEMOCO` symbol is real.
