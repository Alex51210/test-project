CREATE TABLE employees (
    id          BIGSERIAL    PRIMARY KEY,
    full_name   VARCHAR(255) NOT NULL,
    department  VARCHAR(255) NOT NULL,
    position    VARCHAR(255) NOT NULL
);

CREATE INDEX idx_employees_department ON employees (department);
