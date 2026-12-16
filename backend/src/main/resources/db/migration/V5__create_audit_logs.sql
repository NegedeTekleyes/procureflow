CREATE TABLE audit_logs (
                            id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            entity_type  VARCHAR(30)  NOT NULL,
                            entity_id    BIGINT       NOT NULL,
                            action       VARCHAR(30)  NOT NULL,
                            from_status  VARCHAR(20),
                            to_status    VARCHAR(20),
                            actor_id     BIGINT       NOT NULL REFERENCES users(id),
                            comment      VARCHAR(500),
                            details      JSONB,
                            created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
                            CONSTRAINT chk_audit_entity_type CHECK (entity_type IN
                                                                    ('PURCHASE_REQUEST', 'BUDGET', 'USER', 'DEPARTMENT')),
                            CONSTRAINT chk_audit_action CHECK (action IN
                                ('CREATE', 'UPDATE', 'SUBMIT', 'MANAGER_APPROVE', 'FINANCE_APPROVE', 'REJECT',
                                'CANCEL', 'DEDUCT', 'DISABLE', 'ENABLE', 'RESET_PASSWORD'))
    );

CREATE INDEX idx_audit_entity  ON audit_logs (entity_type, entity_id, created_at);
CREATE INDEX idx_audit_actor   ON audit_logs (actor_id, created_at DESC);
CREATE INDEX idx_audit_created ON audit_logs (created_at DESC);