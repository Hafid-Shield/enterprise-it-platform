CREATE TABLE IF NOT EXISTS equipment (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    asset_tag VARCHAR(80) NOT NULL,
    name VARCHAR(150) NOT NULL,
    employee_id UUID,
    UNIQUE (company_id, asset_tag)
);
