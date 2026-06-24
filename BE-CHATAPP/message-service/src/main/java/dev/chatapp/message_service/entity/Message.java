package dev.chatapp.message_service.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
@Document(collection = "messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Message {

    @Id
    private UUID id =  UUID.randomUUID();

    private UUID conversationId;
    private UUID senderId;
    private String messageType;
    private String content;
    private List<Attachment> attachments;

    private UUID replyToMessageId;
    private Long sequenceNo;

    private Instant createdAt;
    private Instant editedAt;
    private Instant deletedAt;

    private String status;
    

}