package com.lien.location.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "partner_locations", schema = "location")
public class PartnerLocation {

    @Id
    @Column(name = "partner_account_id")
    private UUID partnerAccountId;

    @Column(name = "vehicle_type", nullable = false, length = 20)
    private String vehicleType;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lon;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    protected PartnerLocation() {}

    public PartnerLocation(UUID partnerAccountId, String vehicleType, double lat, double lon) {
        this.partnerAccountId = partnerAccountId;
        this.vehicleType = vehicleType;
        this.lat = lat;
        this.lon = lon;
        this.recordedAt = Instant.now();
    }

    public void update(String vehicleType, double lat, double lon) {
        this.vehicleType = vehicleType;
        this.lat = lat;
        this.lon = lon;
        this.recordedAt = Instant.now();
    }

    public UUID getPartnerAccountId() { return partnerAccountId; }
    public String getVehicleType() { return vehicleType; }
    public double getLat() { return lat; }
    public double getLon() { return lon; }
    public Instant getRecordedAt() { return recordedAt; }
}