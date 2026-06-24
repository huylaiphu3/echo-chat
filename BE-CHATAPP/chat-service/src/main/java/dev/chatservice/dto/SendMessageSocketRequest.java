package dev.chatservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record SendMessageSocketRequest(
        String type,
        UUID conversationId,
        String content,
        LocalDateTime timestamp
) {
}
