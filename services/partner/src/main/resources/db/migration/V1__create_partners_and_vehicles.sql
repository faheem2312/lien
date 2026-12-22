CREATE TABLE IF NOT EXISTS partners (
    id               UUID         PRIMARY KEY,
    account_id       UUID         NOT NULL,
    display_name     VARCHAR(150) NOT NULL,
    phone            VARCHAR(30)  NOT NULL,
    approval_status  VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    online           BOOLEAN      NOT NULL DEFAULT FALSE,
    rejection_reason VARCHAR(255),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_partners_account_id UNIQUE (account_id),
    CONSTRAINT chk_partners_approval_status CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE TABLE IF NOT EXISTS vehicles (
    id            UUID         PRIMARY KEY,
    partner_id    UUID         NOT NULL REFERENCES partners (id) ON DELETE CASCADE,
    vehicle_type  VARCHAR(20)  NOT NULL,
    plate_number  VARCHAR(30)  NOT NULL,
    model_name    VARCHAR(100) NOT NULL,
    max_weight_kg NUMERIC(6,2) NOT NULL DEFAULT 15.00,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_vehicles_plate_number UNIQUE (plate_number),
    CONSTRAINT chk_vehicles_type CHECK (vehicle_type IN ('BIKE', 'AUTO', 'SEDAN', 'SUV'))
);

CREATE INDEX IF NOT EXISTS idx_partners_status_online ON partners (approval_status, online);
CREATE INDEX IF NOT EXISTS idx_vehicles_partner_id ON vehicles (partner_id);