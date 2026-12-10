-- Fictional Enterprise IT walkthrough data. Never overwrites a row.
INSERT INTO invoices (id, company_id, created_at, order_id, invoice_number, amount, currency, status) VALUES
    ('48000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', CURRENT_TIMESTAMP - INTERVAL '2 days', '45000000-0000-4000-8000-000000000001', 'DEMO-INV-101', 189.50, 'USD', 'PENDING')
ON CONFLICT DO NOTHING;
