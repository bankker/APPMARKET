-- WukongMarket core registry (M1). Contract: docs/INTEGRATION_CONTRACT.md §2.1–2.4.
-- Versions are immutable (§4 step 3): enforced by the unique(plugin_id, version) constraint plus
-- application-level reject-on-republish. Signing columns (§4) are nullable until M2.

CREATE TABLE plugin (
    plugin_id            VARCHAR(190) PRIMARY KEY,           -- e.g. "acme.invoice-sync"
    name                 VARCHAR(255) NOT NULL,
    summary              VARCHAR(512),
    description          TEXT,
    author               VARCHAR(255),
    category             VARCHAR(128),
    icon_url             VARCHAR(1024),
    latest_version       VARCHAR(64),                        -- denormalized; recomputed on publish
    rating               DOUBLE PRECISION,                   -- 0..5, NULL when unrated
    install_count        BIGINT       NOT NULL DEFAULT 0,
    status               VARCHAR(32)  NOT NULL DEFAULT 'published',  -- published | unlisted | suspended
    pricing_model        VARCHAR(32)  NOT NULL DEFAULT 'free',       -- free | one_time | subscription
    pricing_amount_cents BIGINT,
    pricing_currency     VARCHAR(8),
    pricing_period       VARCHAR(16),                        -- month | year
    pricing_trial_days   INTEGER,
    created_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_plugin_category ON plugin (category);
CREATE INDEX idx_plugin_status   ON plugin (status);

CREATE TABLE plugin_screenshot (
    plugin_id  VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id) ON DELETE CASCADE,
    sort_order INTEGER      NOT NULL DEFAULT 0,
    url        VARCHAR(1024) NOT NULL,
    PRIMARY KEY (plugin_id, sort_order)
);

CREATE TABLE plugin_version (
    id                  BIGSERIAL PRIMARY KEY,
    plugin_id           VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id) ON DELETE CASCADE,
    version             VARCHAR(64)  NOT NULL,
    content_hash        VARCHAR(64)  NOT NULL,               -- lowercase-hex sha256 of artifact bytes
    signature           VARCHAR(1024),                       -- base64; NULL until signed (M2)
    signing_key_id      VARCHAR(128),
    signature_alg       VARCHAR(64),                         -- 'SHA256withRSA'
    manifest_json       TEXT         NOT NULL,               -- canonical v1 manifest JSON
    artifact_storage_key VARCHAR(512) NOT NULL,              -- object-storage key
    artifact_size_bytes BIGINT       NOT NULL,
    published_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT uq_plugin_version UNIQUE (plugin_id, version)  -- immutability anchor
);

CREATE INDEX idx_version_plugin ON plugin_version (plugin_id);
