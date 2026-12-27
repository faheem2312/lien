package com.lien.notification.api;

import com.lien.notification.domain.Notification;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record SendNotificationRequest(
            @NotNull UUID recipientAccountId,
            @NotBlank @Size(max = 80) String eventType,
            @Pattern(regexp = "IN_APP|EMAIL|SMS") String channel,
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 500) String message
    ) {}

    public record NotificationResponse(
            UUID id, UUID recipientAccountId, String eventType, String channel,
            String title, String message, String status, Instant createdAt
    ) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(
                    n.getId(), n.getRecipientAccountId(), n.getEventType(), n.getChannel(),
                    n.getTitle(), n.getMessage(), n.getStatus(), n.getCreatedAt()
            );
        }
    }
}