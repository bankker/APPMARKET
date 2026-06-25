-- Self-serve developer accounts (email + password) so developers can register/login without an
-- operator manually issuing keys. Each account maps 1:1 to a developer; publish keys (wk_pub) stay
-- the programmatic credential.

CREATE TABLE developer_account (
    developer_id  VARCHAR(64) PRIMARY KEY REFERENCES developer (id) ON DELETE CASCADE,
    email         VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,        -- pbkdf2$iterations$salt$hash
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_devaccount_email ON developer_account (lower(email));
