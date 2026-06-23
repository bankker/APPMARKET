-- M5 review/moderation + billing.

-- Plugin review state: draft -> submitted -> in_review -> approved | rejected.
ALTER TABLE plugin ADD COLUMN review_state VARCHAR(32) NOT NULL DEFAULT 'draft';

CREATE TABLE plugin_review (
    id         BIGSERIAL PRIMARY KEY,
    plugin_id  VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id) ON DELETE CASCADE,
    version    VARCHAR(64),
    state      VARCHAR(32)  NOT NULL DEFAULT 'submitted',
    reviewer   VARCHAR(128),
    notes      TEXT,
    findings   TEXT,                                  -- JSON array of auto-lint findings
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    decided_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_review_plugin ON plugin_review (plugin_id);
CREATE INDEX idx_review_state  ON plugin_review (state);

-- A paid install creates a purchase (basis for developer revenue share).
CREATE TABLE plugin_purchase (
    id           BIGSERIAL PRIMARY KEY,
    instance_id  VARCHAR(64)  NOT NULL REFERENCES instance (id) ON DELETE CASCADE,
    plugin_id    VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id),
    developer_id VARCHAR(64),
    amount_cents BIGINT       NOT NULL DEFAULT 0,
    currency     VARCHAR(8),
    model        VARCHAR(32),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_purchase_plugin    ON plugin_purchase (plugin_id);
CREATE INDEX idx_purchase_developer ON plugin_purchase (developer_id);

CREATE TABLE developer_payout (
    id           BIGSERIAL PRIMARY KEY,
    developer_id VARCHAR(64) NOT NULL REFERENCES developer (id) ON DELETE CASCADE,
    amount_cents BIGINT      NOT NULL,
    currency     VARCHAR(8),
    note         VARCHAR(512),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_payout_developer ON developer_payout (developer_id);
