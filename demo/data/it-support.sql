-- Fictional Enterprise IT walkthrough data. Never overwrites a row.
INSERT INTO support_tickets (id, company_id, reporter_id, title, description, status, created_at, technician_id, assigned_at) VALUES
    ('43000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000002', 'Demo monitor stays dark', 'Monitor power light is off after reconnecting the cable.', 'OPEN', CURRENT_TIMESTAMP, NULL, NULL),
    ('43000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000002', 'Demo laptop fan is noisy', 'Fan is loud when idle.', 'ASSIGNED', CURRENT_TIMESTAMP - INTERVAL '2 days', '30000000-0000-4000-8000-000000000003', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('43000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000002', '30000000-0000-4000-8000-000000000007', 'Beta demo keyboard key', 'The space bar sticks.', 'OPEN', CURRENT_TIMESTAMP, NULL, NULL)
ON CONFLICT DO NOTHING;
