-- M4 install/licensing + instance registration (M6 core, needed for instance-authenticated endpoints).

CREATE TABLE instance (
    id          VARCHAR(64) PRIMARY KEY,            -- instanceId
    name        VARCHAR(255) NOT NULL,
    base_url    VARCHAR(1024),
    status      VARCHAR(32)  NOT NULL DEFAULT 'active',  -- active | suspended
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE instance_api_key (
    id           VARCHAR(64) PRIMARY KEY,
    instance_id  VARCHAR(64) NOT NULL REFERENCES instance (id) ON DELETE CASCADE,
    name         VARCHAR(255) NOT NULL,
    key_hash     VARCHAR(128) NOT NULL,
    key_prefix   VARCHAR(32)  NOT NULL,
    revoked      BOOLEAN     NOT NULL DEFAULT FALSE,
    last_used_at TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_instkey_hash     ON instance_api_key (key_hash);
CREATE INDEX idx_instkey_instance ON instance_api_key (instance_id);

-- OAuth client provisioned by WukongMarket; the instance registers it locally and issues tokens.
CREATE TABLE oauth_client (
    client_id          VARCHAR(128) PRIMARY KEY,
    instance_id        VARCHAR(64)  NOT NULL REFERENCES instance (id) ON DELETE CASCADE,
    plugin_id          VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id),
    client_secret_hash VARCHAR(128) NOT NULL,       -- audit only; instance holds the authoritative hash
    scopes             TEXT,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    rotated_at         TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_oauth_client_inst_plugin UNIQUE (instance_id, plugin_id)
);

CREATE TABLE plugin_license (
    id           BIGSERIAL PRIMARY KEY,
    instance_id  VARCHAR(64)  NOT NULL REFERENCES instance (id) ON DELETE CASCADE,
    plugin_id    VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id),
    license_key  VARCHAR(128),                       -- null for free plugins (always active)
    status       VARCHAR(32)  NOT NULL DEFAULT 'active',  -- active | expired | revoked
    grace_seconds BIGINT      NOT NULL DEFAULT 604800,
    expires_at   TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT uq_license_inst_plugin UNIQUE (instance_id, plugin_id)
);
CREATE INDEX idx_license_key ON plugin_license (license_key);

CREATE TABLE plugin_install (
    id           BIGSERIAL PRIMARY KEY,
    instance_id  VARCHAR(64)  NOT NULL REFERENCES instance (id) ON DELETE CASCADE,
    plugin_id    VARCHAR(190) NOT NULL REFERENCES plugin (plugin_id),
    version      VARCHAR(64)  NOT NULL,
    client_id    VARCHAR(128) NOT NULL,
    installed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT uq_install_inst_plugin UNIQUE (instance_id, plugin_id)
);
CREATE INDEX idx_install_instance ON plugin_install (instance_id);
CREATE INDEX idx_install_plugin   ON plugin_install (plugin_id);
