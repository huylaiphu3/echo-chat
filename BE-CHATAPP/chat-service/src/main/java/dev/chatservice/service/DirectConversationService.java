package dev.chatservice.service;

import dev.chatservice.entity.DirectConversation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DirectConversationService {
    void createDirectConversation(UUID conversationId,UUID minUserId, UUID maxUserId);
    Optional<DirectConversation> findByUser1IdAndUser2Id(UUID user1Id, UUID user2Id);
    List<DirectConversation> findByConversationId(UUID conversationId);
}
