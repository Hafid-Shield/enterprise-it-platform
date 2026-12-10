CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    employee_id UUID NOT NULL, event_id UUID NOT NULL, message VARCHAR(500) NOT NULL,
    status VARCHAR(10) NOT NULL CHECK (status IN ('UNREAD', 'READ')),
    read_at TIMESTAMPTZ, CHECK ((status = 'READ') = (read_at IS NOT NULL)), UNIQUE (company_id, employee_id, event_id)
);
CREATE INDEX IF NOT EXISTS notifications_company_idx ON notifications(company_id, created_at DESC);
