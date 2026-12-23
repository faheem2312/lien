INSERT INTO fare_rules (vehicle_type, base_fare_minor, per_km_rate_minor, per_min_rate_minor, minimum_fare_minor, currency)
VALUES
    ('BIKE',  2000,  700, 100,  3000, 'INR'),
    ('AUTO',  3000, 1100, 150,  4500, 'INR'),
    ('SEDAN', 5000, 1500, 200,  8000, 'INR'),
    ('SUV',   7500, 2000, 250, 12000, 'INR')
ON CONFLICT (vehicle_type) DO NOTHING;