package com.lien.pricing.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fare_rules", schema = "pricing")
public class FareRule {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", length = 20)
    private VehicleType vehicleType;

    @Column(name = "base_fare_minor", nullable = false)
    private long baseFareMinor;

    @Column(name = "per_km_rate_minor", nullable = false)
    private long perKmRateMinor;

    @Column(name = "per_min_rate_minor", nullable = false)
    private long perMinRateMinor;

    @Column(name = "minimum_fare_minor", nullable = false)
    private long minimumFareMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FareRule() {}

    public void updateRates(long baseFareMinor, long perKmRateMinor, long perMinRateMinor, long minimumFareMinor) {
        this.baseFareMinor = baseFareMinor;
        this.perKmRateMinor = perKmRateMinor;
        this.perMinRateMinor = perMinRateMinor;
        this.minimumFareMinor = minimumFareMinor;
        this.updatedAt = Instant.now();
    }

    public VehicleType getVehicleType() { return vehicleType; }
    public long getBaseFareMinor() { return baseFareMinor; }
    public long getPerKmRateMinor() { return perKmRateMinor; }
    public long getPerMinRateMinor() { return perMinRateMinor; }
    public long getMinimumFareMinor() { return minimumFareMinor; }
    public String getCurrency() { return currency; }
    public Instant getUpdatedAt() { return updatedAt; }
}