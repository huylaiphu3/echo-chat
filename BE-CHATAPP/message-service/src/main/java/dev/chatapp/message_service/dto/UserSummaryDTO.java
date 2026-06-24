package dev.chatapp.message_service.dto;

import java.util.UUID;

public record UserSummaryDTO(
        UUID id,
        String name,
        String avatar
) {
}
