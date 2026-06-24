package dev.authservice.dto;

import java.util.UUID;

public record GroupMemberOptionsDTO(
        UUID id,
        String name,
        String avatar
) {
}
