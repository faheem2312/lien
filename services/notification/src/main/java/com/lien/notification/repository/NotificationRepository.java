package com.lien.notification.repository;

import com.lien.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByRecipientAccountIdOrderByCreatedAtDesc(UUID recipientAccountId);
}