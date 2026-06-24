package dev.chatservice.dto;

import java.util.List;
import java.util.UUID;

public record GroupSettingConversationDTO(
        UUID conversationId,
        List<MemberDTO> members
) {
}
