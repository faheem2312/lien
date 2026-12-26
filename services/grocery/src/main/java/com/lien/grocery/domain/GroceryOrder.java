package com.lien.grocery.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "grocery_orders", schema = "grocery")
public class GroceryOrder {

    @Id
    private UUID id;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "customer_account_id", nullable = false)
    private UUID customerAccountId;

    @Column(name = "assigned_partner_account_id")
    private UUID assignedPartnerAccountId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "total_minor", nullable = false)
    private long totalMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private GroceryOrderStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GroceryOrder() {}

    public GroceryOrder(UUID id, UUID storeId, UUID customerAccountId, String idempotencyKey, long totalMinor, String currency) {
        this.id = id;
        this.storeId = storeId;
        this.customerAccountId = customerAccountId;
        this.idempotencyKey = idempotencyKey;
        this.totalMinor = totalMinor;
        this.currency = currency;
        this.status = GroceryOrderStatus.PLACED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public GroceryOrderStatus apply(GroceryOrderAction action, UUID actorId, String actorRole) {
        switch (action) {
            case CONFIRM -> {
                requireStatus(GroceryOrderStatus.PLACED, action);
                requireRole(actorRole, "ADMIN");
                this.status = GroceryOrderStatus.CONFIRMED;
            }
            case PACK -> {
                requireStatus(GroceryOrderStatus.CONFIRMED, action);
                requireRole(actorRole, "ADMIN");
                this.status = GroceryOrderStatus.PACKING;
            }
            case MARK_READY -> {
                requireStatus(GroceryOrderStatus.PACKING, action);
                requireRole(actorRole, "ADMIN");
                this.status = GroceryOrderStatus.READY_FOR_PICKUP;
            }
            case PICKUP -> {
                requireStatus(GroceryOrderStatus.READY_FOR_PICKUP, action);
                requireRole(actorRole, "PARTNER");
                this.assignedPartnerAccountId = actorId;
                this.status = GroceryOrderStatus.OUT_FOR_DELIVERY;
            }
            case DELIVER -> {
                requireStatus(GroceryOrderStatus.OUT_FOR_DELIVERY, action);
                if (!"PARTNER".equals(actorRole) || !actorId.equals(this.assignedPartnerAccountId)) {
                    throw new SecurityException("Only the assigned partner can complete delivery");
                }
                this.status = GroceryOrderStatus.DELIVERED;
            }
            case CANCEL -> {
                boolean isOwner = this.customerAccountId.equals(actorId);
                boolean isAdmin = "ADMIN".equals(actorRole);
                if (!isOwner && !isAdmin) {
                    throw new SecurityException("Only the customer or an admin can cancel this order");
                }
                if (this.status == GroceryOrderStatus.OUT_FOR_DELIVERY || this.status == GroceryOrderStatus.DELIVERED || this.status == GroceryOrderStatus.CANCELLED) {
                    throw new IllegalStateException("Cannot cancel order in status " + this.status);
                }
                this.status = GroceryOrderStatus.CANCELLED;
            }
        }
        this.updatedAt = Instant.now();
        return this.status;
    }

    private void requireRole(String actual, String expected) {
        if (!expected.equals(actual)) {
            throw new SecurityException("Role " + expected + " required for this action");
        }
    }

    private void requireStatus(GroceryOrderStatus expected, GroceryOrderAction action) {
        if (this.status != expected) {
            throw new IllegalStateException("Cannot " + action + " order in status " + this.status);
        }
    }

    public UUID getId() { return id; }
    public UUID getStoreId() { return storeId; }
    public UUID getCustomerAccountId() { return customerAccountId; }
    public UUID getAssignedPartnerAccountId() { return assignedPartnerAccountId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public long getTotalMinor() { return totalMinor; }
    public String getCurrency() { return currency; }
    public GroceryOrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}