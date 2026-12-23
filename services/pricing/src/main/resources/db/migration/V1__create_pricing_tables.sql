CREATE TABLE IF NOT EXISTS fare_rules (
    vehicle_type         VARCHAR(20) PRIMARY KEY,
    base_fare_minor      BIGINT      NOT NULL,
    per_km_rate_minor    BIGINT      NOT NULL,
    per_min_rate_minor   BIGINT      NOT NULL,
    minimum_fare_minor   BIGINT      NOT NULL,
    currency             VARCHAR(3)  NOT NULL DEFAULT 'INR',
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_fare_vehicle_type CHECK (vehicle_type IN ('BIKE', 'AUTO', 'SEDAN', 'SUV')),
    CONSTRAINT chk_fare_non_negative CHECK (
        base_fare_minor >= 0 AND
        per_km_rate_minor >= 0 AND
        per_min_rate_minor >= 0 AND
        minimum_fare_minor >= 0
    )
);

CREATE TABLE IF NOT EXISTS quotes (
    id                   UUID             PRIMARY KEY,
    customer_account_id  UUID             NOT NULL,
    service_type         VARCHAR(20)      NOT NULL DEFAULT 'RIDE',
    vehicle_type         VARCHAR(20)      NOT NULL,
    pickup_lat           DOUBLE PRECISION NOT NULL,
    pickup_lon           DOUBLE PRECISION NOT NULL,
    destination_lat      DOUBLE PRECISION NOT NULL,
    destination_lon      DOUBLE PRECISION NOT NULL,
    distance_km          NUMERIC(8,2)     NOT NULL,
    duration_minutes     INTEGER          NOT NULL,
    amount_minor         BIGINT           NOT NULL,
    currency             VARCHAR(3)       NOT NULL DEFAULT 'INR',
    expires_at           TIMESTAMPTZ      NOT NULL,
    created_at           TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_quote_service_type CHECK (service_type IN ('RIDE', 'PARCEL', 'GROCERY')),
    CONSTRAINT chk_quote_vehicle_type CHECK (vehicle_type IN ('BIKE', 'AUTO', 'SEDAN', 'SUV')),
    CONSTRAINT chk_quote_amount_positive CHECK (amount_minor > 0)
);

CREATE INDEX IF NOT EXISTS idx_quotes_customer ON quotes (customer_account_id, created_at DESC);