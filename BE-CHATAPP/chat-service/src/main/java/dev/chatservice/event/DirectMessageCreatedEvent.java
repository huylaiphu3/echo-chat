package dev.chatservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DirectMessageCreatedEvent {
    UUID messageId;
    UUID conversationId;
    UUID senderId;
    String content;
    UUID recipientId;
    String messageType;
    UUID clientMessageId;
    LocalDateTime createdAt;
}
