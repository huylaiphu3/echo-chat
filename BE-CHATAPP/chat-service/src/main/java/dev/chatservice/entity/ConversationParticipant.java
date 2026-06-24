package dev.chatservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "conversation_participants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConversationParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "conversation_id", nullable = true)
    private UUID conversationId;

    @Column(name = "user_id", nullable = true)
    private UUID userId;

    @Column(name = "joined_at", nullable = true)
    private LocalDateTime joinedAt;

    @Column(name = "last_read_message_id")
    private UUID lastReadMessageId;

    @Column(name = "last_read_at")
    private LocalDateTime lastReadAt;

    @Column(name = "last_delivered_message_id")
    private UUID lastDeliveredMessageId;

    @Column(nullable = true)
    private boolean muted;

    @Column(nullable = true)
    private boolean pinned;

    @Column(nullable = true)
    private boolean archived;

    @Column(nullable = true, length = 20)
    private String status;
}
