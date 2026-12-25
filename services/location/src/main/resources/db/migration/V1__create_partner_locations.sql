CREATE TABLE IF NOT EXISTS partner_locations (
    partner_account_id UUID             PRIMARY KEY,
    vehicle_type       VARCHAR(20)      NOT NULL,
    lat                DOUBLE PRECISION NOT NULL,
    lon                DOUBLE PRECISION NOT NULL,
    recorded_at        TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_loc_vehicle_type CHECK (vehicle_type IN ('BIKE', 'AUTO', 'SEDAN', 'SUV')),
    CONSTRAINT chk_loc_lat CHECK (lat BETWEEN -90.0 AND 90.0),
    CONSTRAINT chk_loc_lon CHECK (lon BETWEEN -180.0 AND 180.0)
);

CREATE INDEX IF NOT EXISTS idx_partner_locations_recorded_at ON partner_locations (recorded_at DESC);