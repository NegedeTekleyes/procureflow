CREATE SEQUENCE pr_number_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE purchase_requests (
                                   id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                   request_number    VARCHAR(20)   NOT NULL,
                                   requester_id      BIGINT        NOT NULL REFERENCES users(id),
                                   department_id     BIGINT        NOT NULL REFERENCES departments(id),
                                   title             VARCHAR(200)  NOT NULL,
                                   justification     VARCHAR(2000),
                                   status            VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
                                   total_amount      NUMERIC(19,2) NOT NULL DEFAULT 0,
                                   rejection_reason  VARCHAR(500),
                                   submitted_at      TIMESTAMPTZ,
                                   version           BIGINT        NOT NULL DEFAULT 0,
                                   created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                   updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                   CONSTRAINT uq_pr_request_number UNIQUE (request_number),
                                   CONSTRAINT chk_pr_status CHECK (status IN
                                                                   ('DRAFT', 'SUBMITTED', 'PENDING_FINANCE', 'ORDERED', 'REJECTED', 'CANCELLED')),
                                   CONSTRAINT chk_pr_total CHECK (total_amount >= 0 AND total_amount <= 9999999999.99),
                                   CONSTRAINT chk_pr_rejection_reason CHECK (status <> 'REJECTED' OR rejection_reason IS NOT NULL),
                                   CONSTRAINT chk_pr_submitted_at CHECK (status IN ('DRAFT', 'CANCELLED') OR submitted_at IS NOT NULL)
);

CREATE INDEX idx_pr_requester         ON purchase_requests (requester_id, created_at DESC);
CREATE INDEX idx_pr_department_status ON purchase_requests (department_id, status);
CREATE INDEX idx_pr_status_submitted  ON purchase_requests (status, submitted_at);

CREATE TABLE line_items (
                            id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            purchase_request_id  BIGINT        NOT NULL REFERENCES purchase_requests(id) ON DELETE CASCADE,
                            description          VARCHAR(300)  NOT NULL,
                            quantity             INTEGER       NOT NULL,
                            unit_cost            NUMERIC(19,2) NOT NULL,
                            line_total           NUMERIC(19,2) NOT NULL,
                            CONSTRAINT chk_li_quantity   CHECK (quantity BETWEEN 1 AND 100000),
                            CONSTRAINT chk_li_unit_cost  CHECK (unit_cost >= 0 AND unit_cost <= 9999999.99),
                            CONSTRAINT chk_li_line_total CHECK (line_total = quantity * unit_cost)
);

CREATE INDEX idx_line_items_request ON line_items (purchase_request_id);