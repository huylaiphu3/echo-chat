package dev.chatservice.repository;

import dev.chatservice.dto.GroupSettingConversationDTO;
import dev.chatservice.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;
public interface ConversationRepository {
        Conversation save(Conversation conversation);
        Conversation findById(UUID id);
        void delete(Conversation conversation);
        List<Conversation> findAllGroupByUserId(UUID userId);
        List<Conversation> findAllConversationOneToOne(UUID userId);
}
