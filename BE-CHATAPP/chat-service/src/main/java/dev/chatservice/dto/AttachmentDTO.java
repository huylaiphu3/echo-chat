package dev.chatservice.dto;

import java.util.UUID;

public record AttachmentDTO(
        UUID mediaId,
        String type
) {
}
