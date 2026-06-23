-- M3 Developer Portal: developer identity, publish API keys, and plugin type/trust-tier + ownership.

CREATE TABLE developer (
    id          VARCHAR(64) PRIMARY KEY,           -- e.g. "dev_acme"
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(320),
    verified    BOOLEAN     NOT NULL DEFAULT FALSE, -- "verified-org" badge
    official    BOOLEAN     NOT NULL DEFAULT FALSE, -- first-party (悟空官方)
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE developer_api_key (
    id          VARCHAR(64) PRIMARY KEY,           -- key id, e.g. "dak_..."
    developer_id VARCHAR(64) NOT NULL REFERENCES developer (id) ON DELETE CASCADE,
    name        VARCHAR(255) NOT NULL,
    key_hash    VARCHAR(128) NOT NULL,             -- sha256 hex of the plaintext key (shown once)
    key_prefix  VARCHAR(32)  NOT NULL,             -- non-secret display prefix, e.g. "wk_pub_3f9a"
    scopes      VARCHAR(128) NOT NULL DEFAULT 'publish,sign',
    last_used_at TIMESTAMP WITH TIME ZONE,
    revoked     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_devkey_developer ON developer_api_key (developer_id);
CREATE INDEX idx_devkey_hash      ON developer_api_key (key_hash);

-- Plugin ownership + form. trust_tier is derived from type at publish time.
ALTER TABLE plugin ADD COLUMN developer_id VARCHAR(64) REFERENCES developer (id);
ALTER TABLE plugin ADD COLUMN type         VARCHAR(32);
ALTER TABLE plugin ADD COLUMN trust_tier   VARCHAR(32);

CREATE INDEX idx_plugin_developer ON plugin (developer_id);
CREATE INDEX idx_plugin_type      ON plugin (type);
