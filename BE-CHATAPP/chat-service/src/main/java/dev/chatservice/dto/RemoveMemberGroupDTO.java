package dev.chatservice.dto;

import java.util.List;
import java.util.UUID;

public record RemoveMemberGroupDTO(
        UUID groupId,
        List<UUID> memberIdList
) {
}
