package com.lien.partner.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "partners", schema = "partner")
public class Partner {

    @Id
    private UUID id;

    @Column(name = "account_id", nullable = false, unique = true)
    private UUID accountId;

    @Column(name = "display_name", nullable = false, length = 150)
    private String displayName;

    @Column(nullable = false, length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 30)
    private ApprovalStatus approvalStatus;

    @Column(nullable = false)
    private boolean online;

    @Column(name = "rejection_reason", length = 255)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Partner() {}

    public Partner(UUID id, UUID accountId, String displayName, String phone) {
        this.id = id;
        this.accountId = accountId;
        this.displayName = displayName.trim();
        this.phone = phone.trim();
        this.approvalStatus = ApprovalStatus.PENDING;
        this.online = false;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void approve() {
        this.approvalStatus = ApprovalStatus.APPROVED;
        this.rejectionReason = null;
        this.updatedAt = Instant.now();
    }

    public void reject(String reason) {
        this.approvalStatus = ApprovalStatus.REJECTED;
        this.online = false;
        this.rejectionReason = reason;
        this.updatedAt = Instant.now();
    }

    public void updateAvailability(boolean online) {
        if (online && this.approvalStatus != ApprovalStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED partners can go online");
        }
        this.online = online;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAccountId() { return accountId; }
    public String getDisplayName() { return displayName; }
    public String getPhone() { return phone; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public boolean isOnline() { return online; }
    public String getRejectionReason() { return rejectionReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}