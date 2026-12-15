CREATE TABLE IF NOT EXISTS audit_events (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    actor_id UUID NOT NULL, action VARCHAR(80) NOT NULL, resource_type VARCHAR(80) NOT NULL, resource_id UUID NOT NULL
);
ALTER TABLE audit_events ALTER COLUMN resource_id DROP NOT NULL;

CREATE INDEX IF NOT EXISTS audit_events_company_idx ON audit_events(company_id, created_at DESC);
