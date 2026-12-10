CREATE TABLE IF NOT EXISTS suppliers (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    name VARCHAR(150) NOT NULL, contact_email VARCHAR(254) NOT NULL, UNIQUE (company_id, name)
);
CREATE INDEX IF NOT EXISTS suppliers_company_idx ON suppliers(company_id, created_at DESC);

CREATE TABLE IF NOT EXISTS supplier_deliveries (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    supplier_id UUID NOT NULL REFERENCES suppliers(id), order_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED', 'SHIPPED', 'DELIVERED')), expected_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS supplier_deliveries_company_idx ON supplier_deliveries(company_id, created_at DESC);
