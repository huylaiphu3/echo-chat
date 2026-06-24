package dev.chatapp.message_service.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class MessageSummaryResponse {
    private UUID conversationId;
    private String lastMessage;
    private UUID senderId;
    private Long timestamp;
    private Long unreadCount;
}
