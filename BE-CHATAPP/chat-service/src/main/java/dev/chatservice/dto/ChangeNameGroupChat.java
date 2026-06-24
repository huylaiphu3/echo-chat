package dev.chatservice.dto;

import java.util.UUID;

public record ChangeNameGroupChat(
        UUID groupId,
        String newName
) {
}
