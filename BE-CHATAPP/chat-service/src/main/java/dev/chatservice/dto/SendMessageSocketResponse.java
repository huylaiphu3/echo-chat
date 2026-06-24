package dev.chatservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record SendMessageSocketResponse(
        String type,
        UUID conversationId,
        UUID senderId,
        String content,
        LocalDateTime timestamp
) {
}
