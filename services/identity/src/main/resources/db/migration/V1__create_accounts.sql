CREATE TABLE IF NOT EXISTS accounts (
    id              UUID         PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(30)  NOT NULL,
    status          VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_accounts_email UNIQUE (email),
    CONSTRAINT chk_accounts_role CHECK (role IN ('CUSTOMER', 'PARTNER', 'ADMIN')),
    CONSTRAINT chk_accounts_status CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE INDEX IF NOT EXISTS idx_accounts_role ON accounts (role);