package dev.chatservice.dto;

import java.util.UUID;

public record GroupMemberOptionsDTO(
        UUID id,
        String name,
        String avatar
) {
}
