package dev.chatservice.dto;

import java.util.UUID;

public record CreateDirectConversationRequest(
        UUID targetUserId
) {
}
