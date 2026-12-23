package com.lien.ride.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rides", schema = "ride")
public class Ride {

    @Id
    private UUID id;

    @Column(name = "customer_account_id", nullable = false)
    private UUID customerAccountId;

    @Column(name = "assigned_partner_account_id")
    private UUID assignedPartnerAccountId;

    @Column(name = "quote_id", nullable = false)
    private UUID quoteId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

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

    @Column(name = "estimated_fare_minor", nullable = false)
    private long estimatedFareMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RideStatus status;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Ride() {}

    public Ride(
            UUID id, UUID customerAccountId, UUID quoteId, String idempotencyKey,
            VehicleType vehicleType, double pickupLat, double pickupLon,
            double destinationLat, double destinationLon, long estimatedFareMinor, String currency) {
        this.id = id;
        this.customerAccountId = customerAccountId;
        this.quoteId = quoteId;
        this.idempotencyKey = idempotencyKey;
        this.vehicleType = vehicleType;
        this.pickupLat = pickupLat;
        this.pickupLon = pickupLon;
        this.destinationLat = destinationLat;
        this.destinationLon = destinationLon;
        this.estimatedFareMinor = estimatedFareMinor;
        this.currency = currency;
        this.status = RideStatus.REQUESTED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public RideStatus apply(RideAction action, UUID actorAccountId, String actorRole, String reason) {
        switch (action) {
            case ACCEPT -> {
                requireRole(actorRole, "PARTNER");
                requireStatus(RideStatus.REQUESTED, action);
                this.assignedPartnerAccountId = actorAccountId;
                this.status = RideStatus.ACCEPTED;
            }
            case ARRIVE -> {
                requireAssignedPartner(actorAccountId, actorRole);
                requireStatus(RideStatus.ACCEPTED, action);
                this.status = RideStatus.DRIVER_ARRIVED;
            }
            case START -> {
                requireAssignedPartner(actorAccountId, actorRole);
                requireStatus(RideStatus.DRIVER_ARRIVED, action);
                this.status = RideStatus.IN_PROGRESS;
            }
            case COMPLETE -> {
                requireAssignedPartner(actorAccountId, actorRole);
                requireStatus(RideStatus.IN_PROGRESS, action);
                this.status = RideStatus.COMPLETED;
            }
            case CANCEL -> {
                boolean isOwner = this.customerAccountId.equals(actorAccountId);
                boolean isAdmin = "ADMIN".equals(actorRole);
                if (!isOwner && !isAdmin) {
                    throw new SecurityException("Only the booking customer or an admin can cancel this ride");
                }
                if (this.status == RideStatus.IN_PROGRESS || this.status == RideStatus.COMPLETED || this.status == RideStatus.CANCELLED) {
                    throw new IllegalStateException("Ride cannot be cancelled from status " + this.status);
                }
                this.status = RideStatus.CANCELLED;
                this.cancelReason = reason;
            }
        }
        this.updatedAt = Instant.now();
        return this.status;
    }

    private void requireRole(String actorRole, String expected) {
        if (!expected.equals(actorRole)) {
            throw new SecurityException("Role " + expected + " required for this action");
        }
    }

    private void requireAssignedPartner(UUID actorAccountId, String actorRole) {
        requireRole(actorRole, "PARTNER");
        if (this.assignedPartnerAccountId == null || !this.assignedPartnerAccountId.equals(actorAccountId)) {
            throw new SecurityException("Only the assigned partner can perform this action");
        }
    }

    private void requireStatus(RideStatus expected, RideAction action) {
        if (this.status != expected) {
            throw new IllegalStateException("Cannot " + action + " ride in status " + this.status);
        }
    }

    public UUID getId() { return id; }
    public UUID getCustomerAccountId() { return customerAccountId; }
    public UUID getAssignedPartnerAccountId() { return assignedPartnerAccountId; }
    public UUID getQuoteId() { return quoteId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public VehicleType getVehicleType() { return vehicleType; }
    public double getPickupLat() { return pickupLat; }
    public double getPickupLon() { return pickupLon; }
    public double getDestinationLat() { return destinationLat; }
    public double getDestinationLon() { return destinationLon; }
    public long getEstimatedFareMinor() { return estimatedFareMinor; }
    public String getCurrency() { return currency; }
    public RideStatus getStatus() { return status; }
    public String getCancelReason() { return cancelReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}