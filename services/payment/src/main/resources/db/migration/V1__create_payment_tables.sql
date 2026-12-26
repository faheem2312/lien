CREATE TABLE IF NOT EXISTS payments (
    id                  UUID         PRIMARY KEY,
    booking_id          UUID         NOT NULL,
    service_type        VARCHAR(20)  NOT NULL,
    customer_account_id UUID         NOT NULL,
    partner_account_id  UUID,
    idempotency_key     VARCHAR(100) NOT NULL,
    amount_minor        BIGINT       NOT NULL,
    refunded_minor      BIGINT       NOT NULL DEFAULT 0,
    currency            VARCHAR(3)   NOT NULL DEFAULT 'INR',
    status              VARCHAR(30)  NOT NULL DEFAULT 'SUCCEEDED',
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_payments_customer_idempotency UNIQUE (customer_account_id, idempotency_key),
    CONSTRAINT chk_payments_service_type CHECK (service_type IN ('RIDE', 'PARCEL', 'GROCERY')),
    CONSTRAINT chk_payments_status CHECK (status IN ('SUCCEEDED', 'PARTIALLY_REFUNDED', 'REFUNDED', 'FAILED')),
    CONSTRAINT chk_payments_amounts CHECK (amount_minor > 0 AND refunded_minor >= 0 AND refunded_minor <= amount_minor)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id           UUID         PRIMARY KEY,
    payment_id   UUID         NOT NULL REFERENCES payments (id),
    entry_type   VARCHAR(30)  NOT NULL,
    account_id   UUID,
    amount_minor BIGINT       NOT NULL,
    currency     VARCHAR(3)   NOT NULL DEFAULT 'INR',
    note         VARCHAR(255),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_ledger_entry_type CHECK (entry_type IN ('CHARGE', 'PARTNER_EARNING', 'PLATFORM_FEE', 'REFUND'))
);

CREATE INDEX IF NOT EXISTS idx_payments_customer ON payments (customer_account_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ledger_account_type ON ledger_entries (account_id, entry_type);