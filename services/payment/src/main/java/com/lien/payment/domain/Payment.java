package com.lien.payment.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments", schema = "payment")
public class Payment {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "service_type", nullable = false, length = 20)
    private String serviceType;

    @Column(name = "customer_account_id", nullable = false)
    private UUID customerAccountId;

    @Column(name = "partner_account_id")
    private UUID partnerAccountId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(name = "refunded_minor", nullable = false)
    private long refundedMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Payment() {}

    public Payment(
            UUID id, UUID bookingId, String serviceType, UUID customerAccountId,
            UUID partnerAccountId, String idempotencyKey, long amountMinor, String currency) {
        this.id = id;
        this.bookingId = bookingId;
        this.serviceType = serviceType;
        this.customerAccountId = customerAccountId;
        this.partnerAccountId = partnerAccountId;
        this.idempotencyKey = idempotencyKey;
        this.amountMinor = amountMinor;
        this.refundedMinor = 0;
        this.currency = currency;
        this.status = PaymentStatus.SUCCEEDED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void applyRefund(long refundMinor) {
        if (refundMinor <= 0) {
            throw new IllegalArgumentException("Refund amount must be positive");
        }
        if (this.refundedMinor + refundMinor > this.amountMinor) {
            throw new IllegalStateException("Refund exceeds remaining refundable amount");
        }
        this.refundedMinor += refundMinor;
        this.status = (this.refundedMinor == this.amountMinor)
                ? PaymentStatus.REFUNDED
                : PaymentStatus.PARTIALLY_REFUNDED;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public String getServiceType() { return serviceType; }
    public UUID getCustomerAccountId() { return customerAccountId; }
    public UUID getPartnerAccountId() { return partnerAccountId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public long getAmountMinor() { return amountMinor; }
    public long getRefundedMinor() { return refundedMinor; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}