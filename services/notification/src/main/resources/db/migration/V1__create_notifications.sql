CREATE TABLE IF NOT EXISTS notifications (
    id                   UUID         PRIMARY KEY,
    recipient_account_id UUID         NOT NULL,
    event_type           VARCHAR(80)  NOT NULL,
    channel              VARCHAR(20)  NOT NULL DEFAULT 'IN_APP',
    title                VARCHAR(150) NOT NULL,
    message              VARCHAR(500) NOT NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'DELIVERED',
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_notif_channel CHECK (channel IN ('IN_APP', 'EMAIL', 'SMS')),
    CONSTRAINT chk_notif_status CHECK (status IN ('PENDING', 'DELIVERED', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_notifications_recipient ON notifications (recipient_account_id, created_at DESC);