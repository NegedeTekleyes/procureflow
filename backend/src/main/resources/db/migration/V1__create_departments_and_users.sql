
CREATE TABLE departments (
                             id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             code        VARCHAR(20)  NOT NULL,
                             name        VARCHAR(150) NOT NULL,
                             created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
                             updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
                             CONSTRAINT uq_departments_code UNIQUE (code),
                             CONSTRAINT chk_departments_code_upper CHECK (code = upper(code))
);

CREATE TABLE users (
                       id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       email          VARCHAR(255) NOT NULL,
                       password_hash  VARCHAR(100) NOT NULL,
                       full_name      VARCHAR(150) NOT NULL,
                       role            VARCHAR(20)  NOT NULL,
                       department_id  BIGINT REFERENCES departments(id),
                       enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
                       created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
                       updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),

                       CONSTRAINT uq_users_email UNIQUE (email),
                       CONSTRAINT chk_users_email_lower CHECK (email = lower(email)),
                       CONSTRAINT chk_users_role CHECK (
                           role IN ('EMPLOYEE', 'MANAGER', 'FINANCE', 'ADMIN')
                           ),
                       CONSTRAINT chk_users_department_rule CHECK (
                           (role IN ('EMPLOYEE', 'MANAGER') AND department_id IS NOT NULL)
                               OR
                           (role IN ('FINANCE', 'ADMIN') AND department_id IS NULL)
                           )
);

CREATE INDEX idx_users_department
    ON users (department_id);

CREATE INDEX idx_users_role_enabled
    ON users (role, enabled);
