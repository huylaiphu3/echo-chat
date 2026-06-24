package dev.chatapp.message_service.service.Impl;

import dev.chatapp.message_service.dto.*;
import dev.chatapp.message_service.entity.ConversationCounter;
import dev.chatapp.message_service.entity.Message;
import dev.chatapp.message_service.entity.Message_Receipt;
import dev.chatapp.message_service.repository.MessageReceiptRepository;
import dev.chatapp.message_service.repository.MessageRepository;
import dev.chatapp.message_service.service.MessageService;
import dev.echochatcommon.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private MongoTemplate mongoTemplate;
    @Autowired
    private MessageReceiptRepository messageReceiptRepository;
    @Override
    public List<Message> getMessagesByConversationId(UUID conversationId) {
        return messageRepository.findByConversationIdAndSequenceNoGreaterThan(conversationId, Instant.now().getEpochSecond());
    }

    @Override
    public Message addOrUpdate(Message message) {
        message.setCreatedAt(Instant.now());
        return messageRepository.save(message);
    }

    @Override
    public void deleteById(UUID id) {
        messageRepository.deleteById(id);
    }

    @Override
    public Message getRepplyMessage(UUID repplyMessageId) {
        return null;
    }

    @Override
    public Message createMessageGroup(SendMessageDTO request, UUID creatorId, List<MemberDTO> members) {
        Message message = new Message();
        message.setCreatedAt(Instant.now());
        message.setConversationId(request.conversationId());
        message.setMessageType(request.messageType());
        message.setContent(request.content());
        message.setSenderId(creatorId);
        if (request.replyToMessageId() != null) {
            message.setReplyToMessageId(request.replyToMessageId());
        }
        message.setStatus("ACTIVE");
        message.setSequenceNo(getNextSequence(request.conversationId()));
        message = messageRepository.save(message);
        List<MessageResponse> messageResponses = new ArrayList<>();
            for (MemberDTO memberDTO : members) {
                Message_Receipt receiptResponse = new Message_Receipt();
                receiptResponse.setMessageId(message.getId());
                receiptResponse.setStatus("SENT");
                receiptResponse.setDeliveredAt(Instant.now());
                receiptResponse.setConversationId(request.conversationId());
                receiptResponse.setUserId(memberDTO.id());
                messageReceiptRepository.save(receiptResponse);
            }
        return message;
    }
    @Override
    public Message createMessageOneToOne(SendMessageDTO request, UUID creatorId, UserOneToOneDTO userOneToOneDTO) {
        Message message = new Message();
        message.setCreatedAt(Instant.now());
        message.setConversationId(request.conversationId());
        message.setMessageType(request.messageType());
        message.setContent(request.content());
        message.setSenderId(creatorId);
        if (request.replyToMessageId() != null) {
            message.setReplyToMessageId(request.replyToMessageId());
        }
        message.setStatus("ACTIVE");
        message.setSequenceNo(getNextSequence(request.conversationId()));
        message = messageRepository.save(message);
        Message_Receipt receiptResponse = new Message_Receipt();
        receiptResponse.setMessageId(message.getId());
        receiptResponse.setStatus("SENT");
        receiptResponse.setDeliveredAt(Instant.now());
        receiptResponse.setConversationId(request.conversationId());
        receiptResponse.setUserId(userOneToOneDTO.id());
        messageReceiptRepository.save(receiptResponse);
        return null;
    }
    @Override
    public List<MessageSummaryResponse> getSummary(List<UUID> conversationIds, UUID userId) {
        List<MessageSummaryResponse> results = new ArrayList<>();
        for (UUID conversationId : conversationIds) {
            Query query = Query.query(Criteria.where("conversationId").is(conversationId));
            query.with(Sort.by(Sort.Direction.DESC, "sequenceNo"));
            query.limit(1);
            List<Message> messageLast = mongoTemplate.find(query, Message.class);
            if (!messageLast.isEmpty()) {
                MessageSummaryResponse messageSummaryResponse = new MessageSummaryResponse();
                messageSummaryResponse.setConversationId(conversationId);
                messageSummaryResponse.setTimestamp(messageLast.get(0).getCreatedAt().getEpochSecond());
                messageSummaryResponse.setLastMessage(messageLast.get(0).getContent());
                messageSummaryResponse.setSenderId(messageLast.get(0).getSenderId());
                Query messageQuery = Query.query(
                        Criteria.where("conversationId").is(conversationId)
                                .and("senderId").ne(userId)
                );
                List<Message> messages = mongoTemplate.find(messageQuery, Message.class);
                long unreadCount = 0L;
                for (Message message : messages) {
                    Query receiptQuery = Query.query(
                            Criteria.where("messageId").is(message.getId())
                                    .and("userId").is(userId)
                                    .and("status").is("READ")
                    );

                    boolean isRead = mongoTemplate.exists(receiptQuery, Message_Receipt.class);
                    if (!isRead) {
                        unreadCount++;
                    }
                }
                messageSummaryResponse.setUnreadCount(unreadCount);
                results.add(messageSummaryResponse);
            }
            else {
                MessageSummaryResponse messageSummaryResponse = new MessageSummaryResponse();
                messageSummaryResponse.setConversationId(conversationId);
                messageSummaryResponse.setTimestamp(0L);
                messageSummaryResponse.setLastMessage("");
                messageSummaryResponse.setUnreadCount(0L);
                results.add(messageSummaryResponse);
            }
        }

        return results;
    }

    @Override
    public List<MessageResponse> getMessagesByConversationIdForUser(UUID conversationId, UUID userId, String authHeader, String url, RestTemplate restTemplate, String defaultUrl) {
        Query query = Query.query(Criteria.where("conversationId").is(conversationId));
        query.with(Sort.by(Sort.Direction.ASC, "sequenceNo"));
        List<Message> messages = mongoTemplate.find(query, Message.class);
        List<MessageResponse> messageResponses = new ArrayList<>();
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        HttpEntity<?> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<ApiResponse<List<MemberDTO>>> response =
                restTemplate.exchange(
                        url + conversationId,
                        HttpMethod.GET,
                        requestEntity,
                        new ParameterizedTypeReference<ApiResponse<List<MemberDTO>>>() {}
                );
        List<MemberDTO> members = response.getBody().data();
        Map<UUID, List<SeenByDTO>> seenByMap = new HashMap<>();
        for ( MemberDTO member : members ) {
            Query memberQuery = Query.query(
                    Criteria.where("conversationId").is(conversationId)
                            .and("userId").is(member.id())
                            .and("status").is("READ")
            );
            memberQuery.with(Sort.by(Sort.Direction.DESC, "readAt"));
            memberQuery.limit(1);
            List<Message_Receipt> receipts = mongoTemplate.find(memberQuery, Message_Receipt.class);
            if (!receipts.isEmpty()) {

                Message_Receipt receipt = receipts.get(0);
                UUID messageId = receipt.getMessageId();
                seenByMap
                        .computeIfAbsent(messageId, k -> new ArrayList<>())
                        .add(new SeenByDTO(
                                member.id(),
                                member.name(),
                                member.avatar()
                        ));
            }
        }
        for (Message message : messages) {
            UserInfor senderInfo = fetchUserInfo(userId, message.getSenderId(), authHeader, restTemplate, defaultUrl);
            ReplyToDTO replyToDTO = null;
            if (message.getReplyToMessageId() != null) {
                Message messageReply = messageRepository.findById(message.getReplyToMessageId()).orElse(null);
                if (messageReply != null) {
                    UserInfor replySenderInfo = fetchUserInfo(userId, messageReply.getSenderId(), authHeader, restTemplate, defaultUrl);
                    replyToDTO = new ReplyToDTO(
                            messageReply.getId(),
                            messageReply.getContent(),
                            messageReply.getSenderId().equals(userId),
                            replySenderInfo.name(),
                            messageReply.getSenderId()
                    );
                }
            }
            List<SeenByDTO> seenByDTOs = seenByMap.get(message.getId());
            MessageResponse messageResponse = new MessageResponse(
                    message.getId(),
                    message.getConversationId(),
                    message.getContent(),
                    formatMessengerTime(message.getCreatedAt().atZone(TimeZone.getDefault().toZoneId()).toLocalDateTime()),
                    message.getSenderId().equals(userId),
                    seenByDTOs,
                    replyToDTO,
                    senderInfo.name(),
                    senderInfo.avatar()
            );
            messageResponses.add(messageResponse);
        }
        return messageResponses;
    }

    @Override
    public List<MessageResponse> getMessagesByConversationIdForOneToOne(UUID conversationId, UUID userId, String authHeader, String url, RestTemplate restTemplate, String defaultUrl) {
        Query query = Query.query(Criteria.where("conversationId").is(conversationId));
        query.with(Sort.by(Sort.Direction.ASC, "sequenceNo"));
        List<Message> messages = mongoTemplate.find(query, Message.class);
        List<MessageResponse> messageResponses = new ArrayList<>();
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        HttpEntity<?> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<ApiResponse<UserSummaryDTO>> response =
                restTemplate.exchange(
                        url + conversationId,
                        HttpMethod.GET,
                        requestEntity,
                        new ParameterizedTypeReference<ApiResponse<UserSummaryDTO>>() {}
                );
        UserSummaryDTO userSummaryDTO = response.getBody().data();
        Map<UUID, List<SeenByDTO>> seenByMap = new HashMap<>();
        Query memberQuery = Query.query(
                Criteria.where("conversationId").is(conversationId)
                        .and("userId").is(userSummaryDTO.id())
                        .and("status").is("READ")
        );
        memberQuery.with(Sort.by(Sort.Direction.DESC, "readAt"));
        memberQuery.limit(1);
        List<Message_Receipt> receipts = mongoTemplate.find(memberQuery, Message_Receipt.class);
        if (!receipts.isEmpty()) {

            Message_Receipt receipt = receipts.get(0);
            UUID messageId = receipt.getMessageId();
            seenByMap
                    .computeIfAbsent(messageId, k -> new ArrayList<>())
                    .add(new SeenByDTO(
                            userSummaryDTO.id(),
                            userSummaryDTO.name(),
                            userSummaryDTO.avatar()
                    ));
        }
        for (Message message : messages) {
            UserInfor senderInfo = fetchUserInfo(userId, message.getSenderId(), authHeader, restTemplate, defaultUrl);
            ReplyToDTO replyToDTO = null;
            if (message.getReplyToMessageId() != null) {
                Message messageReply = messageRepository.findById(message.getReplyToMessageId()).orElse(null);
                if (messageReply != null) {
                    UserInfor replySenderInfo = fetchUserInfo(userId, messageReply.getSenderId(), authHeader, restTemplate, defaultUrl);
                    replyToDTO = new ReplyToDTO(
                            messageReply.getId(),
                            messageReply.getContent(),
                            messageReply.getSenderId().equals(userId),
                            replySenderInfo.name(),
                            messageReply.getSenderId()
                    );
                }
            }
            List<SeenByDTO> seenByDTOs = seenByMap.get(message.getId());
            MessageResponse messageResponse = new MessageResponse(
                    message.getId(),
                    message.getConversationId(),
                    message.getContent(),
                    formatMessengerTime(message.getCreatedAt().atZone(TimeZone.getDefault().toZoneId()).toLocalDateTime()),
                    message.getSenderId().equals(userId),
                    seenByDTOs,
                    replyToDTO,
                    senderInfo.name(),
                    senderInfo.avatar()
            );
            messageResponses.add(messageResponse);
        }
        return messageResponses;
    }

    @Override
    public List<Message_Receipt> readAllMessageByUserIdAndConversationId(UUID userId, UUID conversationId) {
        Query messageQuery = Query.query(Criteria.where("userId").is(userId)
                .and("conversationId").is(conversationId)
                .and("status").is("SENT"));
        List<Message_Receipt> receipts = mongoTemplate.find(messageQuery, Message_Receipt.class);
        for (Message_Receipt receipt : receipts) {
            receipt.setStatus("READ");
            receipt.setReadAt(Instant.now());
            messageReceiptRepository.save(receipt);
        }
        return receipts;
    }

    private Long getNextSequence(UUID conversationId) {

        Query query = new Query(
                Criteria.where("_id").is(conversationId)
        );

        Update update = new Update().inc("sequence", 1);

        FindAndModifyOptions options = new FindAndModifyOptions()
                .returnNew(true)
                .upsert(true);

        ConversationCounter counter = mongoTemplate.findAndModify(
                query,
                update,
                options,
                ConversationCounter.class,
                "conversation_counters"
        );

        return counter.getSequence();
    }

    private UserInfor fetchUserInfo(UUID requestUserId, UUID targetUserId, String authHeader, RestTemplate restTemplate, String defaultUrl) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", requestUserId.toString());
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<ApiResponse<UserInfor>> response = restTemplate.exchange(
                defaultUrl + "/auth/users/" + targetUserId,
                HttpMethod.GET,
                request,
                new ParameterizedTypeReference<>() {}
        );

        ApiResponse<UserInfor> body = response.getBody();
        if (body == null || body.data() == null) {
            throw new IllegalStateException("User info service returned null response");
        }

        return body.data();
    }

    public static String formatMessengerTime(LocalDateTime createdAt) {
        LocalDateTime now = LocalDateTime.now();
        Duration duration = Duration.between(createdAt, now);

        long seconds = duration.getSeconds();
        long minutes = duration.toMinutes();
        long hours = duration.toHours();
        long days = duration.toDays();

        if (seconds < 60) {
            return "Vừa xong";
        } else if (minutes < 60) {
            return minutes + " phút trước";
        } else if (hours < 24) {
            return hours + " giờ trước";
        } else if (days == 1) {
            return "Hôm qua " + createdAt.format(DateTimeFormatter.ofPattern("HH:mm"));
        } else if (days < 7) {
            return days + " ngày trước";
        } else {
            return createdAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        }
    }
}
