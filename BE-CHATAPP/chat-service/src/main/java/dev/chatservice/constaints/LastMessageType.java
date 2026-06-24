package dev.chatservice.constaints;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;

@Getter
public enum LastMessageType {
    TEXT("TEXT"), IMAGE("IMAGE"), VIDEO("VIDEO");
    public final String value;

    LastMessageType(String value) {
        this.value = value;
    }

}
