
CREATE TABLE budgets (
                         id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         department_id     BIGINT        NOT NULL REFERENCES departments(id),
                         fiscal_year       INTEGER       NOT NULL,
                         allocated_amount  NUMERIC(19,2) NOT NULL,
                         spent_amount      NUMERIC(19,2) NOT NULL DEFAULT 0,
                         created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                         updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                         CONSTRAINT uq_budgets_department_year UNIQUE (department_id, fiscal_year),
                         CONSTRAINT chk_budgets_year CHECK (fiscal_year BETWEEN 2000 AND 2100),
                         CONSTRAINT chk_budgets_allocated_nonneg CHECK (allocated_amount >= 0),
                         CONSTRAINT chk_budgets_spent_nonneg CHECK (spent_amount >= 0),
                         CONSTRAINT chk_budgets_spent_within_allocated CHECK (spent_amount <= allocated_amount)
);
