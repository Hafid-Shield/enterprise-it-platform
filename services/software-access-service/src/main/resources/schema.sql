CREATE TABLE IF NOT EXISTS software_requests (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    software_name VARCHAR(150) NOT NULL,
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
ALTER TABLE software_requests ADD COLUMN IF NOT EXISTS access_status VARCHAR(12)
    CHECK (access_status IN ('GRANTED', 'REVOKED'));
ALTER TABLE software_requests ADD COLUMN IF NOT EXISTS access_changed_by UUID;
ALTER TABLE software_requests ADD COLUMN IF NOT EXISTS access_changed_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS software_requests_company_idx ON software_requests(company_id, requested_at DESC);
