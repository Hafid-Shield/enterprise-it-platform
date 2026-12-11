CREATE TABLE IF NOT EXISTS support_tickets (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    reporter_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(12) NOT NULL CHECK (status IN ('OPEN', 'ASSIGNED', 'RESOLVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    technician_id UUID,
    assigned_at TIMESTAMPTZ,
    repair_note VARCHAR(2000),
    resolved_at TIMESTAMPTZ,
    CHECK (
        (status = 'OPEN' AND technician_id IS NULL AND assigned_at IS NULL AND repair_note IS NULL AND resolved_at IS NULL)
        OR (status = 'ASSIGNED' AND technician_id IS NOT NULL AND assigned_at IS NOT NULL AND repair_note IS NULL AND resolved_at IS NULL)
        OR (status = 'RESOLVED' AND technician_id IS NOT NULL AND assigned_at IS NOT NULL AND repair_note IS NOT NULL AND resolved_at IS NOT NULL)
    )
);
CREATE INDEX IF NOT EXISTS support_tickets_company_idx ON support_tickets(company_id, created_at DESC);

CREATE TABLE IF NOT EXISTS support_repair_notifications (
    id UUID PRIMARY KEY REFERENCES support_tickets(id),
    company_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    message VARCHAR(500) NOT NULL,
    next_attempt_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS support_repair_notifications_due_idx
    ON support_repair_notifications(next_attempt_at, id);
