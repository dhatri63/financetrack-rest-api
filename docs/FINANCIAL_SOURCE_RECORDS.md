# Point 2 — Traceable historical price and company financial statement records

This add-on supplements `scripts/seed-demo.sql` (fictional loan, repayment, budget and split examples) with actual **dated public reference records** for Infosys (NSE: INFY). The account/holding remains **fictional**. There is **no live market feed**.

## Actual source records

| Type | Field | Observed value | Period | Original source |
|---|---|---|---|---|
| Stock-price history | NSE: INFY closing price | ₹1,035.00/share | 2026-10-01 | [Stock Analysis historical table](https://stockanalysis.com/quote/nse/INFY/history/) (data source: S&P Global Market Intelligence) |
| Company financials | IFRS consolidated revenue | ₹1,53,670 crore | FY2024, ended 2024-03-31 | [Infosys Three Year Overview, INR](https://www.infosys.com/investors/reports-filings/financials/data-sheet.html) |
| Company financials | IFRS consolidated net profit | ₹26,248 crore | FY2024 | [Infosys Three Year Overview](https://www.infosys.com/investors/reports-filings/financials/data-sheet.html) |
| Company financials | IFRS consolidated revenue | ₹1,62,990 crore | FY2025, ended 2025-03-31 | [Infosys Three Year Overview](https://www.infosys.com/investors/reports-filings/financials/data-sheet.html) |
| Company financials | IFRS consolidated net profit | ₹26,750 crore | FY2025 | [Infosys Three Year Overview](https://www.infosys.com/investors/reports-filings/financials/data-sheet.html) |

Stock-price data was historical and may be subject to vendor revisions/corporate-action adjustments. The quote is **not** a current market price. Company-financial figures use ₹ crore rather than rupees; this unit distinction is explicit in both database columns and docs.

## Database record design

- `stock_price_observations`: symbol + exchange + price date is the composite primary key; the source URL is retained.
- `company_financial_snapshots`: symbol + fiscal year-end is the composite primary key; revenues and net profit are stored in **INR crore**, not INR.
- One fictional holding for the already-seeded demo customer Nisha has `symbol=INFY`, `quantity=10`, `current_price=1035` and `total_cost=9500`. The quote date is 2026-10-01, **not** a claim of live pricing. The fictional investment cost is not taken from public disclosures.
- Existing portfolio API endpoints can return the sample holding. The two reference tables are imported directly in SQL and are **not yet exposed through separate REST endpoints**, which the original assignment does not explicitly require for financial statements.

## How to import

**First import `scripts/seed-demo.sql`** from the previous data add-on. Then, in the project root with Docker running, run:

```powershell
$db = ((Get-Content .env | Where-Object { $_ -match '^POSTGRES_DB=' } | Select-Object -First 1) -replace '^POSTGRES_DB=', '').Trim()
$dbUser = ((Get-Content .env | Where-Object { $_ -match '^POSTGRES_USER=' } | Select-Object -First 1) -replace '^POSTGRES_USER=', '').Trim()
Get-Content -Raw .\scripts\seed-public-financial-records.sql | docker compose -f compose.full.yaml exec -T db psql -v ON_ERROR_STOP=1 -U $dbUser -d $db
```

The script is idempotent for these snapshots and the sample holding. It does not delete or rewrite existing records.

## Reproducibility and limitations

- These figures were manually transcribed from the cited public tables for this educational demonstration. They are not automatically refreshed.
- Existing loan/repayment and stock-split exceptions are illustrated in the separate `seed-demo.sql` records. Those examples are **synthetic**, not claimed to be actual loans or split records from Infosys.
- The example is for API demonstration only; it does not constitute a recommendation to buy or sell securities.
