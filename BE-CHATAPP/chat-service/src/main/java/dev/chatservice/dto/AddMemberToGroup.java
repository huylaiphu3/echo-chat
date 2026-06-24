package dev.chatservice.dto;

import java.util.List;
import java.util.UUID;

public record AddMemberToGroup(
        UUID groupId,
        List<UUID> memberIds,
        String role
) {
}
