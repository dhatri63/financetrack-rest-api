-- FinanceTrack Point 2: SYNTHETIC demonstration data (not real investors/market feeds).
-- Safe to rerun. Adds demo-only records and does not delete existing rows.
-- Requires the current application schema to have been created by Spring Boot.
BEGIN;

INSERT INTO customers (name, email, city)
VALUES
 ('Aarav Mehta (Demo)', 'aarav.financetrack.demo@example.com', 'Pune'),
 ('Nisha Kapoor (Demo)', 'nisha.financetrack.demo@example.com', 'Delhi')
ON CONFLICT (email) DO NOTHING;

-- Spending and budget entries are stored in INR, using numeric types.
INSERT INTO budgets (customer_id, category, budget_month, limit_amount)
SELECT c.id, v.category, v.budget_month, v.limit_amount
FROM (VALUES
 ('aarav.financetrack.demo@example.com','Groceries','2026-12',12000.00::numeric),
 ('aarav.financetrack.demo@example.com','Transport','2026-12',5000.00::numeric),
 ('nisha.financetrack.demo@example.com','Rent','2026-12',24000.00::numeric)
) v(email,category,budget_month,limit_amount)
JOIN customers c ON c.email=v.email
WHERE NOT EXISTS (
 SELECT 1 FROM budgets b WHERE b.customer_id=c.id AND b.category=v.category AND b.budget_month=v.budget_month
);

INSERT INTO expenses (customer_id, category, amount, expense_date)
SELECT c.id, v.category, v.amount, v.expense_date
FROM (VALUES
 ('aarav.financetrack.demo@example.com','Groceries',3850.00::numeric,'2026-12-04'::date),
 ('aarav.financetrack.demo@example.com','Groceries',2450.00::numeric,'2026-12-09'::date),
 ('aarav.financetrack.demo@example.com','Transport',1900.00::numeric,'2026-12-08'::date),
 ('nisha.financetrack.demo@example.com','Rent',22000.00::numeric,'2026-12-01'::date),
 ('nisha.financetrack.demo@example.com','Medical',3200.00::numeric,'2026-12-06'::date)
) v(email,category,amount,expense_date)
JOIN customers c ON c.email=v.email
WHERE NOT EXISTS (
 SELECT 1 FROM expenses e
 WHERE e.customer_id=c.id AND e.category=v.category AND e.amount=v.amount AND e.expense_date=v.expense_date
);

-- First EMI due on Sunday 2027-01-10. Provide 2027-01-11 in the API holiday list;
-- schedule should push to Tuesday 2027-01-12 (not a financial payment record).
INSERT INTO loans (customer_id, principal_amount, annual_interest_rate, tenure_months, first_emi_date)
SELECT c.id, 150000.00, 10.50, 12, DATE '2027-01-10'
FROM customers c WHERE c.email='aarav.financetrack.demo@example.com'
AND NOT EXISTS (SELECT 1 FROM loans l WHERE l.customer_id=c.id AND l.principal_amount=150000.00 AND l.first_emi_date=DATE '2027-01-10');

INSERT INTO loans (customer_id, principal_amount, annual_interest_rate, tenure_months, first_emi_date)
SELECT c.id, 60000.00, 9.00, 12, DATE '2026-11-15'
FROM customers c WHERE c.email='nisha.financetrack.demo@example.com'
AND NOT EXISTS (SELECT 1 FROM loans l WHERE l.customer_id=c.id AND l.principal_amount=60000.00 AND l.first_emi_date=DATE '2026-11-15');

-- Demonstration repayment against Nisha's loan; 2026-11-15 was a Sunday.
INSERT INTO loan_repayments (loan_id, installment_number, amount_paid, payment_date)
SELECT l.id,1,5247.09,DATE '2026-11-16'
FROM loans l JOIN customers c ON c.id=l.customer_id
WHERE c.email='nisha.financetrack.demo@example.com'
  AND l.principal_amount=60000.00 AND l.first_emi_date=DATE '2026-11-15'
ON CONFLICT (loan_id, installment_number) DO NOTHING;

-- Split-adjusted demonstration holding: 20 shares @ INR 12,000 each before a 2:1
-- split are 40 shares @ INR 6,000 after; total value remains INR 240,000.
-- Original investment: 2 LAKH = INR 200,000. The database stores INR only.
INSERT INTO portfolio_holdings (customer_id, symbol, quantity, total_cost, current_price)
SELECT c.id,'DEMOCO',40.000000,200000.00,6000.000000
FROM customers c WHERE c.email='aarav.financetrack.demo@example.com'
AND NOT EXISTS (
 SELECT 1 FROM portfolio_holdings p WHERE p.customer_id=c.id AND p.symbol='DEMOCO'
);

COMMIT;

-- Print only demo IDs/counts, not credentials.
SELECT id, name, email FROM customers WHERE email IN
 ('aarav.financetrack.demo@example.com', 'nisha.financetrack.demo@example.com') ORDER BY id;
