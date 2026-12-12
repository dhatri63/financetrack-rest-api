-- FinanceTrack Point 2: cited, historical public reference records.
-- These are historical snapshots, NOT real-time prices or financial advice.
-- Financial statement figures: Infosys FY2024/FY2025 IFRS consolidated INR.
-- Stock price observation: INFY NSE historical close on 2026-10-01.
-- Re-runnable. Leaves existing business/demo records unchanged.
BEGIN;

CREATE TABLE IF NOT EXISTS stock_price_observations (
  symbol VARCHAR(20) NOT NULL,
  exchange VARCHAR(20) NOT NULL,
  price_date DATE NOT NULL,
  closing_price_inr NUMERIC(18,4) NOT NULL CHECK (closing_price_inr > 0),
  source_url TEXT NOT NULL,
  PRIMARY KEY (symbol, exchange, price_date)
);

CREATE TABLE IF NOT EXISTS company_financial_snapshots (
  symbol VARCHAR(20) NOT NULL,
  fiscal_year_end DATE NOT NULL,
  revenue_crore_inr NUMERIC(18,2) NOT NULL CHECK (revenue_crore_inr >= 0),
  net_profit_crore_inr NUMERIC(18,2) NOT NULL,
  source_url TEXT NOT NULL,
  PRIMARY KEY (symbol, fiscal_year_end)
);

INSERT INTO stock_price_observations
  (symbol, exchange, price_date, closing_price_inr, source_url)
VALUES
  ('INFY', 'NSE', DATE '2026-10-01', 1035.00,
   'https://stockanalysis.com/quote/nse/INFY/history/')
ON CONFLICT (symbol, exchange, price_date) DO NOTHING;

-- ₹ crore; net profit is *consolidated net profit* (NOT profit attributable to owners).
INSERT INTO company_financial_snapshots
  (symbol, fiscal_year_end, revenue_crore_inr, net_profit_crore_inr, source_url)
VALUES
  ('INFY', DATE '2024-03-31', 153670.00, 26248.00,
   'https://www.infosys.com/investors/reports-filings/financials/data-sheet.html'),
  ('INFY', DATE '2025-03-31', 162990.00, 26750.00,
   'https://www.infosys.com/investors/reports-filings/financials/data-sheet.html')
ON CONFLICT (symbol, fiscal_year_end) DO NOTHING;

-- Fictional personal holding to demonstrate mapping a cited historical price to an API portfolio.
-- 10 shares x INR 1,035 historical close = INR 10,350 historical marked value.
-- INR 9,500 invested is entirely synthetic; it is NOT a documented trade.
INSERT INTO portfolio_holdings (customer_id, symbol, quantity, total_cost, current_price)
SELECT c.id, 'INFY', 10.000000, 9500.00, 1035.000000
FROM customers c
WHERE c.email = 'nisha.financetrack.demo@example.com'
  AND NOT EXISTS (
    SELECT 1 FROM portfolio_holdings p
    WHERE p.customer_id = c.id AND p.symbol = 'INFY'
  );

COMMIT;

SELECT symbol, exchange, price_date, closing_price_inr
FROM stock_price_observations WHERE symbol='INFY';
SELECT symbol, fiscal_year_end, revenue_crore_inr, net_profit_crore_inr
FROM company_financial_snapshots WHERE symbol='INFY' ORDER BY fiscal_year_end;
SELECT p.symbol, p.quantity, p.total_cost, p.current_price
FROM portfolio_holdings p JOIN customers c ON c.id=p.customer_id
WHERE c.email='nisha.financetrack.demo@example.com' AND p.symbol='INFY';
