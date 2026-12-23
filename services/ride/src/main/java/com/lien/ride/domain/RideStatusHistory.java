package com.lien.ride.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ride_status_history", schema = "ride")
public class RideStatusHistory {

    @Id
    private UUID id;

    @Column(name = "ride_id", nullable = false)
    private UUID rideId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30)
    private RideStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    private RideStatus toStatus;

    @Column(name = "actor_account_id", nullable = false)
    private UUID actorAccountId;

    @Column(name = "actor_role", nullable = false, length = 30)
    private String actorRole;

    @Column(length = 255)
    private String reason;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected RideStatusHistory() {}

    public RideStatusHistory(
            UUID id, UUID rideId, RideStatus fromStatus, RideStatus toStatus,
            UUID actorAccountId, String actorRole, String reason) {
        this.id = id;
        this.rideId = rideId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actorAccountId = actorAccountId;
        this.actorRole = actorRole;
        this.reason = reason;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getRideId() { return rideId; }
    public RideStatus getFromStatus() { return fromStatus; }
    public RideStatus getToStatus() { return toStatus; }
    public UUID getActorAccountId() { return actorAccountId; }
    public String getActorRole() { return actorRole; }
    public String getReason() { return reason; }
    public Instant getOccurredAt() { return occurredAt; }
}