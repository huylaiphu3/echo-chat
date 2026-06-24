package dev.chatservice.dto;

import dev.chatservice.entity.ConversationParticipant;

import java.util.List;
import java.util.UUID;

public record CreateDirectConversationResponse(
        UUID conversationId,
        String type,
        String title,
        String avatarUrl,
        List<ConversationParticipant> conversationParticipant
) {
}
