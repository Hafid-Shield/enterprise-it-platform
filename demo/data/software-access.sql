-- Fictional Enterprise IT walkthrough data. Never overwrites a row.
INSERT INTO software_requests (id, company_id, employee_id, software_name, reason, status, requested_at) VALUES
    ('42000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000002', 'Demo IntelliJ IDEA', 'Java development', 'PENDING', CURRENT_TIMESTAMP),
    ('42000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002', '30000000-0000-4000-8000-000000000007', 'Beta demo PDF editor', 'Edit training notes', 'PENDING', CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;
