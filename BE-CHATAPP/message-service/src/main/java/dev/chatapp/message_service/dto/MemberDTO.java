package dev.chatapp.message_service.dto;

import java.util.UUID;

public record MemberDTO (
        UUID id,
        String name,
        String avatar,
        String role
){
}
