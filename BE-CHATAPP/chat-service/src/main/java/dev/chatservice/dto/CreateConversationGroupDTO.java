package dev.chatservice.dto;

import java.util.List;
import java.util.UUID;

public record CreateConversationGroupDTO(
        String name,
        String avatarUrl,
        List<UUID> memberIds
) {
}
