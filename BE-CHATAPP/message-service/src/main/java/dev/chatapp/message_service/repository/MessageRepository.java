package dev.chatapp.message_service.repository;

import dev.chatapp.message_service.entity.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface MessageRepository extends MongoRepository<Message, UUID> {
    List<Message> findByConversationIdOrderBySequenceNoAsc(UUID conversationId);

    List<Message> findByConversationIdAndSequenceNoGreaterThan(
            UUID conversationId,
            Long sequenceNo
    );
}
