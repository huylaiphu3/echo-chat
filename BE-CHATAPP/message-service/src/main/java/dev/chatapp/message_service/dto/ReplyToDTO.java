package dev.chatapp.message_service.dto;

import java.util.UUID;

public record ReplyToDTO(
        UUID id,
        String text,
        boolean isOwn,
        String senderName,
        UUID senderId

) {
}
