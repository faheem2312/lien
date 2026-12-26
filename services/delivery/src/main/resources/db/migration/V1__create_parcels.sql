CREATE TABLE IF NOT EXISTS parcels (
    id                          UUID             PRIMARY KEY,
    customer_account_id         UUID             NOT NULL,
    assigned_partner_account_id UUID,
    quote_id                    UUID             NOT NULL,
    idempotency_key             VARCHAR(100)     NOT NULL,
    vehicle_type                VARCHAR(20)      NOT NULL,
    recipient_name              VARCHAR(150)     NOT NULL,
    recipient_phone             VARCHAR(30)      NOT NULL,
    weight_kg                   NUMERIC(6,2)     NOT NULL,
    description                 VARCHAR(255)     NOT NULL,
    pickup_lat                  DOUBLE PRECISION NOT NULL,
    pickup_lon                  DOUBLE PRECISION NOT NULL,
    destination_lat             DOUBLE PRECISION NOT NULL,
    destination_lon             DOUBLE PRECISION NOT NULL,
    estimated_fare_minor        BIGINT           NOT NULL,
    currency                    VARCHAR(3)       NOT NULL DEFAULT 'INR',
    status                      VARCHAR(30)      NOT NULL DEFAULT 'CREATED',
    delivery_otp_hash           VARCHAR(255)     NOT NULL,
    otp_expires_at              TIMESTAMPTZ      NOT NULL,
    otp_attempts                INTEGER          NOT NULL DEFAULT 0,
    proof_note                  VARCHAR(255),
    delivered_at                TIMESTAMPTZ,
    created_at                  TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_parcels_customer_idempotency UNIQUE (customer_account_id, idempotency_key),
    CONSTRAINT chk_parcels_vehicle_type CHECK (vehicle_type IN ('BIKE', 'AUTO', 'SEDAN', 'SUV')),
    CONSTRAINT chk_parcels_status CHECK (status IN ('CREATED', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')),
    CONSTRAINT chk_parcels_weight_positive CHECK (weight_kg > 0)
);

CREATE INDEX IF NOT EXISTS idx_parcels_customer ON parcels (customer_account_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_parcels_partner ON parcels (assigned_partner_account_id, status);