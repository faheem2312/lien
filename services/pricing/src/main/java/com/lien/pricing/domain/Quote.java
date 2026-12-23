package com.lien.pricing.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quotes", schema = "pricing")
public class Quote {

    @Id
    private UUID id;

    @Column(name = "customer_account_id", nullable = false)
    private UUID customerAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_type", nullable = false, length = 20)
    private ServiceType serviceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    @Column(name = "pickup_lat", nullable = false)
    private double pickupLat;

    @Column(name = "pickup_lon", nullable = false)
    private double pickupLon;

    @Column(name = "destination_lat", nullable = false)
    private double destinationLat;

    @Column(name = "destination_lon", nullable = false)
    private double destinationLon;

    @Column(name = "distance_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Quote() {}

    public Quote(
            UUID id, UUID customerAccountId, ServiceType serviceType, VehicleType vehicleType,
            double pickupLat, double pickupLon, double destinationLat, double destinationLon,
            BigDecimal distanceKm, int durationMinutes, long amountMinor, String currency, Instant expiresAt) {
        this.id = id;
        this.customerAccountId = customerAccountId;
        this.serviceType = serviceType;
        this.vehicleType = vehicleType;
        this.pickupLat = pickupLat;
        this.pickupLon = pickupLon;
        this.destinationLat = destinationLat;
        this.destinationLon = destinationLon;
        this.distanceKm = distanceKm;
        this.durationMinutes = durationMinutes;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCustomerAccountId() { return customerAccountId; }
    public ServiceType getServiceType() { return serviceType; }
    public VehicleType getVehicleType() { return vehicleType; }
    public double getPickupLat() { return pickupLat; }
    public double getPickupLon() { return pickupLon; }
    public double getDestinationLat() { return destinationLat; }
    public double getDestinationLon() { return destinationLon; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public int getDurationMinutes() { return durationMinutes; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
}