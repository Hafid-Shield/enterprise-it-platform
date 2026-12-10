CREATE TABLE IF NOT EXISTS invoices (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    order_id UUID NOT NULL, invoice_number VARCHAR(100) NOT NULL,
    amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0), currency VARCHAR(3) NOT NULL,
    status VARCHAR(12) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'PAID')),
    paid_at TIMESTAMPTZ, CHECK ((status = 'PAID') = (paid_at IS NOT NULL)), UNIQUE (company_id, order_id, invoice_number)
);
CREATE INDEX IF NOT EXISTS invoices_company_idx ON invoices(company_id, created_at DESC);
