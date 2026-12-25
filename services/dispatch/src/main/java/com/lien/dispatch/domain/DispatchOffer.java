package com.lien.dispatch.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dispatch_offers", schema = "dispatch")
public class DispatchOffer {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "service_type", nullable = false, length = 20)
    private String serviceType;

    @Column(name = "vehicle_type", nullable = false, length = 20)
    private String vehicleType;

    @Column(name = "partner_account_id", nullable = false)
    private UUID partnerAccountId;

    @Column(name = "distance_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OfferStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DispatchOffer() {}

    public DispatchOffer(
            UUID id, UUID bookingId, String serviceType, String vehicleType,
            UUID partnerAccountId, BigDecimal distanceKm, Instant expiresAt) {
        this.id = id;
        this.bookingId = bookingId;
        this.serviceType = serviceType;
        this.vehicleType = vehicleType;
        this.partnerAccountId = partnerAccountId;
        this.distanceKm = distanceKm;
        this.status = OfferStatus.PENDING;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public String getServiceType() { return serviceType; }
    public String getVehicleType() { return vehicleType; }
    public UUID getPartnerAccountId() { return partnerAccountId; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public OfferStatus getStatus() { return status; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}