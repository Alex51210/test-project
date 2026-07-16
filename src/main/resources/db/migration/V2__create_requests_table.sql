CREATE TABLE requests (
    id              BIGSERIAL    PRIMARY KEY,
    number          VARCHAR(50)  NOT NULL UNIQUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    author_id       BIGINT       NOT NULL REFERENCES employees(id),
    performer_id    BIGINT       NOT NULL REFERENCES employees(id),
    description     TEXT         NOT NULL,
    deadline        DATE         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'NEW'
);

CREATE INDEX idx_requests_author_id    ON requests (author_id);
CREATE INDEX idx_requests_performer_id ON requests (performer_id);
CREATE INDEX idx_requests_status       ON requests (status);
CREATE INDEX idx_requests_deadline     ON requests (deadline);
