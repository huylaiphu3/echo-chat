package dev.chatservice.dto;

import java.util.UUID;

public record SendMessageDTO(
        UUID conversationId,
        UUID replyToMessageId,
        String messageType,
        String content
) {
}
