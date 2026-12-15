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
ALTER TABLE supplier_deliveries ADD COLUMN IF NOT EXISTS received_quantity INTEGER CHECK (received_quantity > 0);
ALTER TABLE supplier_deliveries ADD COLUMN IF NOT EXISTS receipt_reference VARCHAR(80);
ALTER TABLE supplier_deliveries DROP CONSTRAINT IF EXISTS supplier_deliveries_status_check;
ALTER TABLE supplier_deliveries ADD CONSTRAINT supplier_deliveries_status_check
    CHECK (status IN ('CONFIRMED', 'SHIPPED', 'PARTIAL', 'DELIVERED'));
CREATE UNIQUE INDEX IF NOT EXISTS supplier_delivery_receipt_idx
    ON supplier_deliveries(company_id, order_id, receipt_reference) WHERE receipt_reference IS NOT NULL;
CREATE INDEX IF NOT EXISTS supplier_delivery_order_idx ON supplier_deliveries(company_id, order_id);
CREATE TABLE IF NOT EXISTS supplier_delivery_orders (
    company_id UUID NOT NULL,
    order_id UUID NOT NULL,
    PRIMARY KEY (company_id, order_id)
);
CREATE INDEX IF NOT EXISTS supplier_deliveries_company_idx ON supplier_deliveries(company_id, created_at DESC);
