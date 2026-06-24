package dev.chatapp.message_service.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;
@Document(collection = "message_receipts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Message_Receipt {
    @Id
    private UUID id = UUID.randomUUID();

    private UUID messageId;
    private UUID userId;
    private UUID conversationId;

    private String status; // READ, DELIVERED, SENT...

    private Instant deliveredAt;
    private Instant readAt;
}
