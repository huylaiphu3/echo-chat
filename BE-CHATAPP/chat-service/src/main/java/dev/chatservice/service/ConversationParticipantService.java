package dev.chatservice.service;

import java.util.UUID;

public interface ConversationParticipantService {
    void addParticipant(UUID conversationId, UUID participantId);
}
