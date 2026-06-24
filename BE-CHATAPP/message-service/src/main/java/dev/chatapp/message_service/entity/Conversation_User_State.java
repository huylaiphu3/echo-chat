package dev.chatapp.message_service.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "conversation_user_state")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Conversation_User_State {
    @Id
    private UUID id = UUID.randomUUID();

    private UUID userId;
    private UUID conversationId;

    private UUID lastMessageId;
    private String lastMessagePreview;
    private Instant lastMessageAt;

    private Long lastReadSequenceNo;
    private Integer unreadCount;

    private boolean pinned;
    private boolean archived;

    private Instant updatedAt;
}
