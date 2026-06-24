package dev.chatservice.dto;

import java.util.UUID;

public record CallSignalRequest(
        UUID toUserId,
        UUID conversationId,
        String signalType,   // OFFER | ANSWER | ICE | END | REJECT
        String payload       // SDP or ICE candidate serialized as JSON
) {
}
