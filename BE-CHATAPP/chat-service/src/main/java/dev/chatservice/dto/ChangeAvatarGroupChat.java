package dev.chatservice.dto;

import java.util.UUID;

public record ChangeAvatarGroupChat(
        UUID groupId,
        String avatarUrl
) {
}
