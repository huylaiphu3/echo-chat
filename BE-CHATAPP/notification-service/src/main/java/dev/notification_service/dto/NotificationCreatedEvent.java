package dev.notification_service.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationCreatedEvent(
        UUID notificationId,
        UUID userId,
        String type,
        String title,
        String content,
        String referenceType,
        UUID referenceId,
        boolean isRead,
        LocalDateTime createdAt
) {}
