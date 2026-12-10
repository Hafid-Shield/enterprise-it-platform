CREATE TABLE IF NOT EXISTS documents (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    filename VARCHAR(180) NOT NULL, content BYTEA NOT NULL CHECK (octet_length(content) BETWEEN 1 AND 1048576)
);
CREATE INDEX IF NOT EXISTS documents_company_idx ON documents(company_id, created_at DESC);
