package dev.chatapp.message_service.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

@Document(collection = "conversation_counters")
@Data
public class ConversationCounter {

    @Id
    private UUID id; // conversationId

    private Long sequence;
}
