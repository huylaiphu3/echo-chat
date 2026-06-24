package dev.chatapp.message_service.dto;

import java.util.List;
import java.util.UUID;

public record MessageCreatedEvent(
        String authHeader,
        UUID messageId,
        UUID conversationId,
        UUID senderId,
        UUID replyToMessageId,
        String messageType,
        String conversationType,
        String content,
        List<MemberDTO> members,
        UserOneToOneDTO userOneToOneDTO,
        long timestamp
) {}