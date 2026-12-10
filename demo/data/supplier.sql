-- Fictional Enterprise IT walkthrough data. Never overwrites a row.
INSERT INTO suppliers (id, company_id, created_at, name, contact_email) VALUES
    ('46000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', CURRENT_TIMESTAMP - INTERVAL '2 days', 'Demo North Office', 'orders@example.test'),
    ('46000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002', CURRENT_TIMESTAMP - INTERVAL '2 days', 'Beta demo supplier', 'beta-orders@example.test')
ON CONFLICT DO NOTHING;

INSERT INTO supplier_deliveries (id, company_id, created_at, supplier_id, order_id, status, expected_at) VALUES
    ('47000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', CURRENT_TIMESTAMP - INTERVAL '2 days', '46000000-0000-4000-8000-000000000001', '45000000-0000-4000-8000-000000000001', 'CONFIRMED', CURRENT_TIMESTAMP + INTERVAL '3 days')
ON CONFLICT DO NOTHING;
