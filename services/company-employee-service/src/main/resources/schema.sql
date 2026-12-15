CREATE TABLE IF NOT EXISTS companies (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL
);

CREATE TABLE IF NOT EXISTS departments (
    company_id UUID NOT NULL REFERENCES companies(id),
    id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    PRIMARY KEY (company_id, id)
);

CREATE TABLE IF NOT EXISTS employees (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id),
    department_id UUID NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    job_title VARCHAR(150) NOT NULL,
    FOREIGN KEY (company_id, department_id) REFERENCES departments(company_id, id)
);

CREATE INDEX IF NOT EXISTS employees_company_idx ON employees(company_id);

ALTER TABLE employees ADD COLUMN IF NOT EXISTS support_technician BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE employees ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
