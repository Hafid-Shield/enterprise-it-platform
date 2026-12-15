CREATE TABLE IF NOT EXISTS purchase_requests (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(12) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    requested_at TIMESTAMPTZ NOT NULL,
    decided_by UUID,
    decided_at TIMESTAMPTZ,
    CHECK (
        (status = 'PENDING' AND decided_by IS NULL AND decided_at IS NULL)
        OR (status <> 'PENDING' AND decided_by IS NOT NULL AND decided_at IS NOT NULL AND decided_by <> employee_id)
    )
);
CREATE INDEX IF NOT EXISTS purchase_requests_company_idx ON purchase_requests(company_id, requested_at DESC);

CREATE UNIQUE INDEX IF NOT EXISTS purchase_requests_company_id_idx ON purchase_requests(company_id, id);

CREATE TABLE IF NOT EXISTS purchase_orders (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    request_id UUID NOT NULL UNIQUE,
    supplier_name VARCHAR(150) NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    created_at TIMESTAMPTZ NOT NULL,
    FOREIGN KEY (company_id, request_id) REFERENCES purchase_requests(company_id, id)
);

ALTER TABLE purchase_orders ADD COLUMN IF NOT EXISTS agreed_total NUMERIC(14, 2);
ALTER TABLE purchase_orders ADD COLUMN IF NOT EXISTS currency VARCHAR(3);

CREATE TABLE IF NOT EXISTS purchase_decision_notifications (
    id UUID PRIMARY KEY REFERENCES purchase_requests(id),
    company_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    message VARCHAR(500) NOT NULL,
    next_attempt_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS purchase_decision_notifications_due_idx
    ON purchase_decision_notifications(next_attempt_at, id);
