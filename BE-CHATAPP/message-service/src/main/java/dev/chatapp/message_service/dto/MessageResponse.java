package dev.chatapp.message_service.dto;

import java.util.List;
import java.util.UUID;

public record MessageResponse(
        UUID id,
        UUID conversationId,
        String text,
        String time,
        boolean isOwn,
        List<SeenByDTO> seenBy,
        ReplyToDTO replyTo,
        String senderName,
        String senderAvatar
) {
}
