package com.lien.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications", schema = "notification")
public class Notification {

    @Id
    private UUID id;

    @Column(name = "recipient_account_id", nullable = false)
    private UUID recipientAccountId;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    @Column(nullable = false, length = 20)
    private String channel;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Notification() {}

    public Notification(UUID id, UUID recipientAccountId, String eventType, String channel, String title, String message) {
        this.id = id;
        this.recipientAccountId = recipientAccountId;
        this.eventType = eventType;
        this.channel = channel;
        this.title = title;
        this.message = message;
        this.status = "DELIVERED";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getRecipientAccountId() { return recipientAccountId; }
    public String getEventType() { return eventType; }
    public String getChannel() { return channel; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}