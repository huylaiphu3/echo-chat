package dev.chatservice.service.serviceImpl;

import dev.chatservice.entity.ConversationParticipant;
import dev.chatservice.repository.ConversationParticipantRepository;
import dev.chatservice.service.ConversationParticipantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ConversationParticipantServiceImpl implements ConversationParticipantService {
    @Autowired
    private ConversationParticipantRepository conversationParticipantRepository;
    @Override
    public void addParticipant(UUID conversationId, UUID participantId) {
        ConversationParticipant creatorParticipant = new ConversationParticipant();
        creatorParticipant.setConversationId(conversationId);
        creatorParticipant.setUserId(participantId);
        creatorParticipant.setJoinedAt(LocalDateTime.now());
        creatorParticipant.setMuted(false);
        creatorParticipant.setPinned(false);
        creatorParticipant.setArchived(false);
        creatorParticipant.setStatus("ACTIVE");
        conversationParticipantRepository.save(creatorParticipant);
    }
}
