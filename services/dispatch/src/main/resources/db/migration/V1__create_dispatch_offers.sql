CREATE TABLE IF NOT EXISTS dispatch_offers (
    id                 UUID         PRIMARY KEY,
    booking_id         UUID         NOT NULL,
    service_type       VARCHAR(20)  NOT NULL,
    vehicle_type       VARCHAR(20)  NOT NULL,
    partner_account_id UUID         NOT NULL,
    distance_km        NUMERIC(8,2) NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    expires_at         TIMESTAMPTZ  NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_offer_service_type CHECK (service_type IN ('RIDE', 'PARCEL', 'GROCERY')),
    CONSTRAINT chk_offer_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'SUPERSEDED')),
    CONSTRAINT uk_offer_booking_partner UNIQUE (booking_id, partner_account_id)
);

-- Database-level safety net: at most ONE accepted offer per booking!
CREATE UNIQUE INDEX IF NOT EXISTS uk_dispatch_one_accepted_per_booking
    ON dispatch_offers (booking_id)
    WHERE status = 'ACCEPTED';

CREATE INDEX IF NOT EXISTS idx_dispatch_offers_partner ON dispatch_offers (partner_account_id, status);