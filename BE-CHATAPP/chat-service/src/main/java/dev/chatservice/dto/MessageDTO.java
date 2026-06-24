package dev.chatservice.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageDTO(
         UUID id,
         UUID conversationId,
         UUID senderId,
         String messageType,
         String content,
         List<AttachmentDTO> attachments,
         UUID replyToMessageId,
         Long sequenceNo,
         Instant createdAt,
         Instant editedAt,
         Instant deletedAt,
         String status
) {
}
