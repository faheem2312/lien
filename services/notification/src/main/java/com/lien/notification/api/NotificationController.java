package com.lien.notification.api;

import com.lien.notification.api.NotificationDtos.*;
import com.lien.notification.domain.Notification;
import com.lien.notification.repository.NotificationRepository;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/me")
    public ResponseEntity<List<NotificationResponse>> listMine(Authentication auth) {
        UUID accountId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(
                repository.findByRecipientAccountIdOrderByCreatedAtDesc(accountId)
                        .stream().map(NotificationResponse::from).toList());
    }

    @PostMapping("/send")
    public ResponseEntity<NotificationResponse> send(@Valid @RequestBody SendNotificationRequest req) {
        String channel = req.channel() != null ? req.channel() : "IN_APP";
        Notification saved = repository.save(new Notification(
                UUID.randomUUID(), req.recipientAccountId(), req.eventType(), channel, req.title(), req.message()));
        return ResponseEntity.status(HttpStatus.CREATED).body(NotificationResponse.from(saved));
    }
}