package dev.chatservice.dto;

import java.util.UUID;

public record UserOneToOneDTO (
        UUID id,
        String name,
        String avatar
) {
}
