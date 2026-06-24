package dev.chatapp.message_service.service;

import dev.chatapp.message_service.dto.*;
import dev.chatapp.message_service.entity.Message;
import dev.chatapp.message_service.entity.Message_Receipt;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;

public interface MessageService {
    List<Message> getMessagesByConversationId(UUID conversationId);
    Message addOrUpdate(Message message);
    void deleteById(UUID id);
    Message getRepplyMessage(UUID repplyMessageId);
    Message createMessageGroup(SendMessageDTO request, UUID creatorId, List<MemberDTO> members);
    List<MessageSummaryResponse> getSummary(List<UUID> conversationId, UUID userId);
    List<MessageResponse> getMessagesByConversationIdForUser(UUID conversationId, UUID userId, String authHeader, String url, RestTemplate restTemplate, String defaultUrl);
    List<MessageResponse> getMessagesByConversationIdForOneToOne(UUID conversationId, UUID userId, String authHeader, String url, RestTemplate restTemplate, String defaultUrl);
    List<Message_Receipt> readAllMessageByUserIdAndConversationId(UUID userId, UUID conversationId);
    Message createMessageOneToOne(SendMessageDTO request, UUID creatorId, UserOneToOneDTO userOneToOneDTO);
}
