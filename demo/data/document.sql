-- Fictional Enterprise IT walkthrough data. Never overwrites a row.
INSERT INTO documents (id, company_id, created_at, filename, content) VALUES
    ('49000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', CURRENT_TIMESTAMP - INTERVAL '2 days', 'demo-dock-invoice.txt', convert_to('Fictional invoice DEMO-INV-101: 2 laptop docks, total USD 189.50.', 'UTF8')),
    ('49000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002', CURRENT_TIMESTAMP - INTERVAL '2 days', 'beta-demo-note.txt', convert_to('Fictional Beta IT equipment note.', 'UTF8'))
ON CONFLICT DO NOTHING;
