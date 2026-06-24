package dev.chatservice.dto;

import java.util.UUID;

public record ConversationDTO(
        UUID id,
        String name,
        String avatar,
        String status,
        String lastMessage,
        boolean lastMessageIsOwn,
        String timestamp,
        Long unread,
        boolean isGroup,
        UUID participantId
) {

}
