package dev.chatapp.message_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SendMessageRequest(
        @NotBlank String conversationId,
        @NotBlank String text,
        UUID replyToMessageId
) {}
