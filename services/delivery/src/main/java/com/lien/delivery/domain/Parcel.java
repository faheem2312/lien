package com.lien.delivery.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "parcels", schema = "delivery")
public class Parcel {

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

    @Column(name = "recipient_name", nullable = false, length = 150)
    private String recipientName;

    @Column(name = "recipient_phone", nullable = false, length = 30)
    private String recipientPhone;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(nullable = false, length = 255)
    private String description;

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
    private ParcelStatus status;

    @Column(name = "delivery_otp_hash", nullable = false, length = 255)
    private String deliveryOtpHash;

    @Column(name = "otp_expires_at", nullable = false)
    private Instant otpExpiresAt;

    @Column(name = "otp_attempts", nullable = false)
    private int otpAttempts;

    @Column(name = "proof_note", length = 255)
    private String proofNote;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Parcel() {}

    public Parcel(
            UUID id, UUID customerAccountId, UUID quoteId, String idempotencyKey,
            VehicleType vehicleType, String recipientName, String recipientPhone,
            BigDecimal weightKg, String description,
            double pickupLat, double pickupLon, double destinationLat, double destinationLon,
            long estimatedFareMinor, String currency, String deliveryOtpHash, Instant otpExpiresAt) {
        this.id = id;
        this.customerAccountId = customerAccountId;
        this.quoteId = quoteId;
        this.idempotencyKey = idempotencyKey;
        this.vehicleType = vehicleType;
        this.recipientName = recipientName.trim();
        this.recipientPhone = recipientPhone.trim();
        this.weightKg = weightKg;
        this.description = description.trim();
        this.pickupLat = pickupLat;
        this.pickupLon = pickupLon;
        this.destinationLat = destinationLat;
        this.destinationLon = destinationLon;
        this.estimatedFareMinor = estimatedFareMinor;
        this.currency = currency;
        this.status = ParcelStatus.CREATED;
        this.deliveryOtpHash = deliveryOtpHash;
        this.otpExpiresAt = otpExpiresAt;
        this.otpAttempts = 0;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void assign(UUID partnerAccountId, String actorRole) {
        requireStatus(ParcelStatus.CREATED, ParcelAction.ASSIGN);
        if (!"PARTNER".equals(actorRole)) {
            throw new SecurityException("Only a PARTNER can accept a parcel assignment");
        }
        this.assignedPartnerAccountId = partnerAccountId;
        this.status = ParcelStatus.ASSIGNED;
        this.updatedAt = Instant.now();
    }

    public void markPickedUp(UUID actorAccountId, String actorRole) {
        requireStatus(ParcelStatus.ASSIGNED, ParcelAction.PICKUP);
        requireAssignedPartner(actorAccountId, actorRole);
        this.status = ParcelStatus.PICKED_UP;
        this.updatedAt = Instant.now();
    }

    public void markInTransit(UUID actorAccountId, String actorRole) {
        requireStatus(ParcelStatus.PICKED_UP, ParcelAction.IN_TRANSIT);
        requireAssignedPartner(actorAccountId, actorRole);
        this.status = ParcelStatus.IN_TRANSIT;
        this.updatedAt = Instant.now();
    }

    public void markDelivered(UUID actorAccountId, String actorRole, String proofNote) {
        requireStatus(ParcelStatus.IN_TRANSIT, ParcelAction.DELIVER);
        requireAssignedPartner(actorAccountId, actorRole);
        this.status = ParcelStatus.DELIVERED;
        this.proofNote = proofNote;
        this.deliveredAt = Instant.now();
        this.updatedAt = this.deliveredAt;
    }

    public void recordFailedOtpAttempt() {
        this.otpAttempts++;
        this.updatedAt = Instant.now();
    }

    public void cancel(UUID actorAccountId, String actorRole) {
        boolean isOwner = this.customerAccountId.equals(actorAccountId);
        boolean isAdmin = "ADMIN".equals(actorRole);
        if (!isOwner && !isAdmin) {
            throw new SecurityException("Only the sender or an admin can cancel this parcel");
        }
        if (this.status == ParcelStatus.IN_TRANSIT || this.status == ParcelStatus.DELIVERED || this.status == ParcelStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel parcel in status " + this.status);
        }
        this.status = ParcelStatus.CANCELLED;
        this.updatedAt = Instant.now();
    }

    private void requireAssignedPartner(UUID actorAccountId, String actorRole) {
        if (!"PARTNER".equals(actorRole) || this.assignedPartnerAccountId == null || !this.assignedPartnerAccountId.equals(actorAccountId)) {
            throw new SecurityException("Only the assigned partner can perform this action");
        }
    }

    private void requireStatus(ParcelStatus expected, ParcelAction action) {
        if (this.status != expected) {
            throw new IllegalStateException("Cannot " + action + " parcel in status " + this.status);
        }
    }

    public UUID getId() { return id; }
    public UUID getCustomerAccountId() { return customerAccountId; }
    public UUID getAssignedPartnerAccountId() { return assignedPartnerAccountId; }
    public UUID getQuoteId() { return quoteId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public VehicleType getVehicleType() { return vehicleType; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public BigDecimal getWeightKg() { return weightKg; }
    public String getDescription() { return description; }
    public double getPickupLat() { return pickupLat; }
    public double getPickupLon() { return pickupLon; }
    public double getDestinationLat() { return destinationLat; }
    public double getDestinationLon() { return destinationLon; }
    public long getEstimatedFareMinor() { return estimatedFareMinor; }
    public String getCurrency() { return currency; }
    public ParcelStatus getStatus() { return status; }
    public String getDeliveryOtpHash() { return deliveryOtpHash; }
    public Instant getOtpExpiresAt() { return otpExpiresAt; }
    public int getOtpAttempts() { return otpAttempts; }
    public String getProofNote() { return proofNote; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}