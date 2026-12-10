CREATE TABLE IF NOT EXISTS equipment (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    asset_tag VARCHAR(80) NOT NULL,
    name VARCHAR(150) NOT NULL,
    employee_id UUID,
    UNIQUE (company_id, asset_tag)
);

CREATE TABLE IF NOT EXISTS equipment_events (
    sequence_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    employee_id UUID NOT NULL,
    action VARCHAR(12) NOT NULL CHECK (action IN ('ASSIGNED', 'RETURNED')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS equipment_events_equipment_idx
    ON equipment_events(equipment_id, sequence_id DESC);
