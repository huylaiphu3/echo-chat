package dev.chatapp.message_service.dto;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public record SendMessageDTO(
        UUID conversationId,
        UUID replyToMessageId,
        String messageType,
        String content
) {
}
