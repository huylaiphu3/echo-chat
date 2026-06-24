package dev.chatservice.repository;

import dev.chatservice.entity.DirectConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DirectConversationRepository extends JpaRepository<DirectConversation, UUID> {
    Optional<DirectConversation> findByUser1IdAndUser2Id(UUID user1Id, UUID user2Id);
    @Query("SELECT dc FROM DirectConversation dc WHERE dc.conversationId = :conversationId")
    List<DirectConversation> findDirectConversationsByConversationId(@Param("conversationId")UUID conversationId);
}
