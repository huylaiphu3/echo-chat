package dev.chatservice.dto;

import java.util.UUID;

public record TypingRequest(UUID conversationId, boolean isTyping) {}
