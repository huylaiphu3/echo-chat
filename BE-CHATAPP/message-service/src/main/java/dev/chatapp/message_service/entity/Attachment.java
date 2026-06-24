package dev.chatapp.message_service.entity;

import java.util.UUID;

public class Attachment {
    private UUID mediaId;
    private String type;

    public Attachment() {
    }

    public UUID getMediaId() {
        return mediaId;
    }

    public void setMediaId(UUID mediaId) {
        this.mediaId = mediaId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
