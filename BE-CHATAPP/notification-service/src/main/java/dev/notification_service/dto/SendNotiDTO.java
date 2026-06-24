package dev.notification_service.dto;

import java.util.UUID;

public record SendNotiDTO(
        String type,
        String title,
        String content,
        String referenceType,
        UUID referenceId
) {
}
