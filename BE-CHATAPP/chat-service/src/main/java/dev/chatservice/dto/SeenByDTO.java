package dev.chatservice.dto;

import java.util.UUID;

public record SeenByDTO (
        UUID userId,
        String name,
        String avatar
) {

}
