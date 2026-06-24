package dev.chatservice.service.serviceImpl;

import dev.chatservice.entity.DirectConversation;
import dev.chatservice.repository.DirectConversationRepository;
import dev.chatservice.service.DirectConversationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class DirectConversationServiceImpl implements DirectConversationService {
    @Autowired
    private DirectConversationRepository directConversationRepository;
    @Override
    public void createDirectConversation(UUID conversationId, UUID minUserId, UUID maxUserId) {
        DirectConversation directConversation = new DirectConversation();
        directConversation.setConversationId(conversationId);
        directConversation.setUser1Id(minUserId);
        directConversation.setUser2Id(maxUserId);
        directConversation.setCreatedAt(LocalDateTime.now());
        directConversationRepository.save(directConversation);

    }

    @Override
    public Optional<DirectConversation> findByUser1IdAndUser2Id(UUID user1Id, UUID user2Id) {
        return directConversationRepository.findByUser1IdAndUser2Id(user1Id, user2Id);
    }

    @Override
    public List<DirectConversation> findByConversationId(UUID conversationId) {
        return directConversationRepository.findDirectConversationsByConversationId(conversationId);
    }
}
