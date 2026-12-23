CREATE TABLE IF NOT EXISTS rides (
    id                          UUID             PRIMARY KEY,
    customer_account_id         UUID             NOT NULL,
    assigned_partner_account_id UUID,
    quote_id                    UUID             NOT NULL,
    idempotency_key             VARCHAR(100)     NOT NULL,
    vehicle_type                VARCHAR(20)      NOT NULL,
    pickup_lat                  DOUBLE PRECISION NOT NULL,
    pickup_lon                  DOUBLE PRECISION NOT NULL,
    destination_lat             DOUBLE PRECISION NOT NULL,
    destination_lon             DOUBLE PRECISION NOT NULL,
    estimated_fare_minor        BIGINT           NOT NULL,
    currency                    VARCHAR(3)       NOT NULL DEFAULT 'INR',
    status                      VARCHAR(30)      NOT NULL DEFAULT 'REQUESTED',
    cancel_reason               VARCHAR(255),
    created_at                  TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_rides_customer_idempotency UNIQUE (customer_account_id, idempotency_key),
    CONSTRAINT chk_rides_vehicle_type CHECK (vehicle_type IN ('BIKE', 'AUTO', 'SEDAN', 'SUV')),
    CONSTRAINT chk_rides_status CHECK (status IN ('REQUESTED', 'ACCEPTED', 'DRIVER_ARRIVED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE TABLE IF NOT EXISTS ride_status_history (
    id               UUID         PRIMARY KEY,
    ride_id          UUID         NOT NULL REFERENCES rides (id) ON DELETE CASCADE,
    from_status      VARCHAR(30),
    to_status        VARCHAR(30)  NOT NULL,
    actor_account_id UUID         NOT NULL,
    actor_role       VARCHAR(30)  NOT NULL,
    reason           VARCHAR(255),
    occurred_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_rides_customer ON rides (customer_account_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rides_partner ON rides (assigned_partner_account_id, status);
CREATE INDEX IF NOT EXISTS idx_ride_history_ride ON ride_status_history (ride_id, occurred_at);