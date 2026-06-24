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
@Table(name = "direct_conversations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DirectConversation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user1_id", nullable = true)
    private UUID user1Id;

    @Column(name = "user2_id", nullable = true)
    private UUID user2Id;

    @Column(name = "conversation_id", nullable = true, unique = true)
    private UUID conversationId;

    @Column(name = "created_at", nullable = true)
    private LocalDateTime createdAt;
}
