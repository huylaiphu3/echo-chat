package dev.chatservice.dto;

import java.util.UUID;

public record UserSummaryDTO(
        UUID id,
        String name,
        String avatar
) {
}
