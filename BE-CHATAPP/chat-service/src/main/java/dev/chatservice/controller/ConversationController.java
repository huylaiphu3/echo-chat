package dev.chatservice.controller;

import dev.chatservice.configs.RabbitConfig;
import dev.chatservice.dto.*;
import dev.chatservice.entity.Conversation;
import dev.chatservice.entity.DirectConversation;
import dev.chatservice.entity.GroupMember;
import dev.chatservice.event.CreateConversationEvent;
import dev.chatservice.event.MessageReadEvent;
import dev.chatservice.repository.DirectConversationRepository;
import dev.chatservice.repository.GroupMemberRepository;
import dev.chatservice.service.ConversationService;
import dev.chatservice.service.DirectConversationService;
import dev.chatservice.service.UserStatusService;
import dev.echochatcommon.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/chat")
@Validated
public class ConversationController {
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter CONVERSATION_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final RestTemplate restTemplate;

    public ConversationController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }
    @Autowired
    private ConversationService conversationService;
    @Autowired
    private DirectConversationService directConversationService;
    @Autowired
    private UserStatusService userStatusService;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    @Autowired
    private DirectConversationRepository directConversationRepository;
    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Value("${message.service.url}")
    private String messageServiceUrl;

    @PostMapping("/typing")
    public ApiResponse<Void> sendTyping(
            @RequestHeader("X-User-Id") String userId,
            @RequestBody TypingRequest request
    ) {
        UUID senderId = UUID.fromString(userId);
        UUID conversationId = request.conversationId();
        Conversation conversation = conversationService.findConversationById(conversationId);
        if (conversation == null) return ApiResponse.success(null);

        java.util.Map<String, Object> payload = java.util.Map.of(
                "type", "TYPING",
                "conversationId", conversationId.toString(),
                "senderId", userId,
                "isTyping", request.isTyping()
        );

        if ("DIRECT".equals(conversation.getType())) {
            directConversationRepository
                    .findDirectConversationsByConversationId(conversationId)
                    .stream().findFirst()
                    .ifPresent(dc -> {
                        UUID otherId = dc.getUser1Id().equals(senderId) ? dc.getUser2Id() : dc.getUser1Id();
                        messagingTemplate.convertAndSendToUser(otherId.toString(), "/queue/notifications", payload);
                    });
        } else {
            groupMemberRepository.getByGroupId(conversationId).stream()
                    .map(dev.chatservice.entity.GroupMember::getUserId)
                    .filter(uid -> !uid.equals(senderId))
                    .forEach(uid -> messagingTemplate.convertAndSendToUser(uid.toString(), "/queue/notifications", payload));
        }
        return ApiResponse.success(null);
    }

    // ── WebRTC 1-1 video call signaling relay (offer/answer/ICE/end/reject) ──────
    @PostMapping("/call/signal")
    public ApiResponse<Void> sendCallSignal(
            @RequestHeader("X-User-Id") String userId,
            @RequestBody CallSignalRequest request
    ) {
        if (request.toUserId() == null || request.signalType() == null) {
            return ApiResponse.success(null);
        }
        org.slf4j.LoggerFactory.getLogger(ConversationController.class)
                .info("CALL_SIGNAL {} : {} -> {}", request.signalType(), userId, request.toUserId());
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("type", "CALL_SIGNAL");
        payload.put("signalType", request.signalType());   // OFFER | ANSWER | ICE | END | REJECT
        payload.put("conversationId", request.conversationId() != null ? request.conversationId().toString() : null);
        payload.put("fromUserId", userId);
        payload.put("payload", request.payload());          // SDP or ICE candidate as JSON string
        messagingTemplate.convertAndSendToUser(
                request.toUserId().toString(), "/queue/notifications", payload);
        return ApiResponse.success(null);
    }

    @PostMapping("/direct/create-or-open")
    public ApiResponse<UUID> createOrOpenDirectConversation(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody CreateDirectConversationRequest createDirectConversationRequest, @RequestHeader("Authorization") String authHeader) {
        UUID conversationId = conversationService.createDirectConversation(UUID.fromString(userId), createDirectConversationRequest);
        Conversation conversation = conversationService.findConversationById(conversationId);
        if (conversation == null) {
            throw new RuntimeException("Conversation not found");
        }
        List<MemberDTO> members = null;
        UserOneToOneDTO userOneToOneDTO = null;
        if (conversation.getType().equals("DIRECT")) {
            userOneToOneDTO = conversationService.findOneToOneUser(conversation.getId(), UUID.fromString(userId), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        } else {
            members = conversationService.findAllMemberByConversationId(conversation.getId(), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        }
        CreateConversationEvent createConversationEvent = new CreateConversationEvent();
        createConversationEvent.setMembers(members);
        createConversationEvent.setUserOneToOneDTO(userOneToOneDTO);
        createConversationEvent.setConversationType(conversation.getType());
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.CREATE_CONVERSATION,
                createConversationEvent
        );
        return ApiResponse.success(conversationId);
    }

    @GetMapping({"/search-users", "/chat/search-users"})
    public ApiResponse<List<UserDTO>> searchUsers(@RequestParam("keyword") String keyword, @RequestHeader("X-User-Id") String userId, @RequestHeader("Authorization") String authHeader) {
         String url = UriComponentsBuilder
                 .fromUriString(messageServiceUrl + "/auth/users/search")
                 .queryParam("keyword", keyword)
                 .toUriString();
         HttpHeaders headers = new HttpHeaders();
         headers.set("Authorization", authHeader);
         headers.set("X-User-Id", userId);
         headers.setContentType(MediaType.APPLICATION_JSON);
         HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<ApiResponse<List<UserDTO>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );
        return response.getBody();
    }
    @PostMapping("/create-conversation-group")
    public ApiResponse<UUID> createConversationGroup(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody CreateConversationGroupDTO request, @RequestHeader("Authorization") String authHeader) {
        UUID conversationId = conversationService.createConversationGroup(UUID.fromString(userId),request);
        Conversation conversation = conversationService.findConversationById(conversationId);
        if (conversation == null) {
            throw new RuntimeException("Conversation not found");
        }
        List<MemberDTO> members = null;
        UserOneToOneDTO userOneToOneDTO = null;
        if (conversation.getType().equals("DIRECT")) {
            userOneToOneDTO = conversationService.findOneToOneUser(conversation.getId(), UUID.fromString(userId), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        } else {
            members = conversationService.findAllMemberByConversationId(conversation.getId(), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        }
        CreateConversationEvent createConversationEvent = new CreateConversationEvent();
        createConversationEvent.setMembers(members);
        createConversationEvent.setUserOneToOneDTO(userOneToOneDTO);
        createConversationEvent.setConversationType(conversation.getType());
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.CREATE_CONVERSATION,
                createConversationEvent
        );
        return ApiResponse.success(conversationId);
    }
    @PostMapping("/change-name-group")
    public ApiResponse<Conversation> changeNameGroup(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody ChangeNameGroupChat request){
        Conversation conversation = conversationService.changeNameGroup(UUID.fromString(userId), request);
        return ApiResponse.success(conversation);
    }
    @PostMapping("/add-members-group")
    public ApiResponse<List<GroupMember>> addMembersToGroup(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody AddMemberToGroup request) {
        List<GroupMember> groupMembers = conversationService.addMemberToConversation(UUID.fromString(userId), request);
        return ApiResponse.success(groupMembers);
    }
    @PostMapping("/change-avatar")
    public ApiResponse<Conversation> changeAvatarGroup(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody ChangeAvatarGroupChat request){
        return ApiResponse.success(conversationService.changeAvatarGroup(UUID.fromString(userId), request));
    }
    @PostMapping("/remove-member-group")
    public ApiResponse<List<GroupMember>> removeMemberGroup(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody RemoveMemberGroupDTO request) {
        return ApiResponse.success(conversationService.removeMemberGroup(UUID.fromString(userId), request));
    }
    @GetMapping("/get/conversations")
    public ApiResponse<List<ConversationDTO>> getConversations(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("Authorization") String authHeader
    ) {
        UUID currentUserId = UUID.fromString(userId);

        List<Conversation> groupConversations = conversationService.getAllGroupByUserId(currentUserId);
        List<Conversation> directConversations = conversationService.findAllConversationOneToOne(currentUserId);

        HttpHeaders headers = buildHeaders(userId, authHeader);

        List<UUID> allConversationIds = new ArrayList<>();
        allConversationIds.addAll(groupConversations.stream().map(Conversation::getId).toList());
        allConversationIds.addAll(directConversations.stream().map(Conversation::getId).toList());

        Map<UUID, MessageSummaryResponse> summaryMap = fetchSummaryMap(allConversationIds, headers);

        List<ConversationWithTimestamp> combinedConversations = new ArrayList<>();

        groupConversations.forEach(conversation -> {
            MessageMeta messageMeta = extractMessageMeta(summaryMap.get(conversation.getId()), currentUserId);
            combinedConversations.add(new ConversationWithTimestamp(
                    new ConversationDTO(
                            conversation.getId(),
                            conversation.getTitle(),
                            conversation.getAvatarUrl(),
                            conversation.getStatus(),
                            messageMeta.lastMessage(),
                            messageMeta.lastMessageIsOwn(),
                            messageMeta.timestampLabel(),
                            messageMeta.unreadCount(),
                            true,
                            null
                    ),
                    messageMeta.timestamp()
            ));
        });

        directConversations.stream()
                .map(conversation -> buildDirectConversationDTO(conversation, currentUserId, headers, summaryMap))
                .filter(Objects::nonNull)
                .forEach(combinedConversations::add);

        List<ConversationDTO> result = combinedConversations.stream()
                .sorted((c1, c2) -> Long.compare(c2.timestamp(), c1.timestamp()))
                .map(ConversationWithTimestamp::conversation)
                .toList();

        return ApiResponse.success(result);
    }

    private HttpHeaders buildHeaders(String userId, String authHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId);
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private Map<UUID, MessageSummaryResponse> fetchSummaryMap(List<UUID> conversationIds, HttpHeaders headers) {
        if (conversationIds.isEmpty()) {
            return Collections.emptyMap();
        }

        HttpEntity<List<UUID>> requestEntity = new HttpEntity<>(conversationIds, headers);
        ResponseEntity<List<MessageSummaryResponse>> response = restTemplate.exchange(
                messageServiceUrl + "/messages/summary",
                HttpMethod.POST,
                requestEntity,
                new ParameterizedTypeReference<>() {}
        );

        List<MessageSummaryResponse> summaries = Optional.ofNullable(response.getBody()).orElse(Collections.emptyList());
        return summaries.stream()
                .filter(summary -> summary.getConversationId() != null)
                .collect(Collectors.toMap(
                        MessageSummaryResponse::getConversationId,
                        summary -> summary,
                        (existing, duplicate) -> existing
                ));
    }

    private MessageMeta extractMessageMeta(MessageSummaryResponse summary, UUID currentUserId) {
        if (summary == null) {
            return new MessageMeta("", 0L, "", false, 0L);
        }

        long timestamp = summary.getTimestamp() != null ? summary.getTimestamp() : 0L;
        String timestampLabel = timestamp > 0
                ? Instant.ofEpochSecond(timestamp).atZone(VIETNAM_ZONE).format(CONVERSATION_TIME_FORMATTER)
                : "";

        return new MessageMeta(
                Optional.ofNullable(summary.getLastMessage()).orElse(""),
                Optional.ofNullable(summary.getUnreadCount()).orElse(0L),
                timestampLabel,
                currentUserId.equals(summary.getSenderId()),
                timestamp
        );
    }

    private ConversationWithTimestamp buildDirectConversationDTO(
            Conversation conversation,
            UUID currentUserId,
            HttpHeaders headers,
            Map<UUID, MessageSummaryResponse> summaryMap
    ) {
        Optional<DirectConversation> directConversationOptional = directConversationService
                .findByConversationId(conversation.getId())
                .stream()
                .findFirst();

        if (directConversationOptional.isEmpty()) {
            return null;
        }

        DirectConversation directConversation = directConversationOptional.get();
        UUID otherUserId = directConversation.getUser1Id().equals(currentUserId)
                ? directConversation.getUser2Id()
                : directConversation.getUser1Id();

        UserInfor otherUser = fetchUserInfo(otherUserId, headers);
        MessageMeta messageMeta = extractMessageMeta(summaryMap.get(conversation.getId()), currentUserId);

        return new ConversationWithTimestamp(
                new ConversationDTO(
                        conversation.getId(),
                        otherUser.name(),
                        otherUser.avatar(),
                        userStatusService.getLastSeen(otherUserId.toString()),
                        messageMeta.lastMessage(),
                        messageMeta.lastMessageIsOwn(),
                        messageMeta.timestampLabel(),
                        messageMeta.unreadCount(),
                        false,
                        otherUserId
                ),
                messageMeta.timestamp()
        );
    }

    private UserInfor fetchUserInfo(UUID userId, HttpHeaders headers) {
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<ApiResponse<UserInfor>> response = restTemplate.exchange(
                messageServiceUrl + "/auth/users/" + userId,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<>() {}
        );

        ApiResponse<UserInfor> body = response.getBody();
        if (body == null || body.data() == null) {
            throw new RuntimeException("User info service returned null response");
        }

        return body.data();
    }

    private record MessageMeta(String lastMessage, Long unreadCount, String timestampLabel, boolean lastMessageIsOwn,
                               long timestamp) {
    }

    private record ConversationWithTimestamp(ConversationDTO conversation, long timestamp) {
    }

    @GetMapping("/get-group-member-option")
    public ApiResponse<List<GroupMemberOptionsDTO>> getGroupMemberOptions(@RequestHeader("X-User-Id") String userId
            , @RequestHeader("Authorization") String authHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId);
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String url = messageServiceUrl + "/auth/get-group-option-member";

        HttpEntity<String> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<ApiResponse<List<GroupMemberOptionsDTO>>> response =
                restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        requestEntity,
                        new ParameterizedTypeReference<>() {}
                );
        return response.getBody();
    }
    @GetMapping("/get/group-setting")
    public ApiResponse<List<GroupSettingConversationDTO>> getGroupsSetting(@RequestHeader("X-User-Id") String userId
             , @RequestHeader("Authorization") String authHeader) {
        String url = messageServiceUrl + "/auth/users/";
        List<GroupSettingConversationDTO> groupSettingConversationDTOS = conversationService.findAllGroupSettingByUserId(UUID.fromString(userId), authHeader, restTemplate, url);
        return ApiResponse.success(groupSettingConversationDTOS);
    }
    @GetMapping("/get/member/{id}")
    public ApiResponse<List<MemberDTO>> getMembersByConversationId(@RequestHeader("X-User-Id") String userId, @PathVariable("id") UUID conversationId
            , @RequestHeader("Authorization") String authHeader) {
        List<MemberDTO> members = conversationService.findAllMemberByConversationId(conversationId, authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        return ApiResponse.success(members);
    }
    @GetMapping("/get/user/one-to-one/{id}")
    public ApiResponse<UserOneToOneDTO> getUserOneToOneByConversationId(@RequestHeader("X-User-Id") String userId, @PathVariable("id") UUID conversationId
            , @RequestHeader("Authorization") String authHeader) {
        UserOneToOneDTO userOneToOneDTO = conversationService.findOneToOneUser(conversationId, UUID.fromString(userId), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        return ApiResponse.success(userOneToOneDTO);
    }
    @PostMapping("/send/message")
    public ApiResponse<?> sendMessage(@RequestHeader("X-User-Id") String userId, @RequestBody SendMessageDTO request,@RequestHeader("Authorization") String authHeader) {
        Conversation conversation = conversationService.findConversationById(request.conversationId());
        if (conversation == null) {
            throw new RuntimeException("Conversation not found");
        }
        List<MemberDTO> members = null;
        UserOneToOneDTO userOneToOneDTO = null;
        if (conversation.getType().equals("DIRECT")) {
            userOneToOneDTO = conversationService.findOneToOneUser(conversation.getId(), UUID.fromString(userId), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        } else {
            members = conversationService.findAllMemberByConversationId(conversation.getId(), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        }
        MessageCreatedEvent messageCreatedEvent = new MessageCreatedEvent(
                authHeader,
                UUID.randomUUID(),
                request.conversationId(),
                UUID.fromString(userId),
                request.replyToMessageId(),
                request.messageType(),
                conversation.getType(),
                request.content(),
                members,
                userOneToOneDTO,
                System.currentTimeMillis()
        );
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.MESSAGE_CREATED,
                messageCreatedEvent
        );
        return ApiResponse.success(messageCreatedEvent);
//        if (conversation.getType().equals("DIRECT")) {
//            String url = messageServiceUrl + "/messages/send/message/one-to-one";
//            HttpHeaders headers = new HttpHeaders();
//            headers.set("X-User-Id", userId);
//            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            HttpEntity<SendMessageDTO> requestEntity = new HttpEntity<>(request, headers);
//            ResponseEntity<ApiResponse<MessageDTO>> response = restTemplate.exchange(
//                    url,
//                    HttpMethod.POST,
//                    requestEntity,
//                    new ParameterizedTypeReference<>() {}
//            );
//            if (response.getBody() == null) {
//                throw new RuntimeException("Message service returned null response");
//            }
//            return ApiResponse.success(response.getBody());
//        } else {
//
//            String url = messageServiceUrl + "/messages/send/message";
//            HttpHeaders headers = new HttpHeaders();
//            headers.set("X-User-Id", userId);
//            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            HttpEntity<SendMessageDTO> requestEntity = new HttpEntity<>(request, headers);
//            ResponseEntity<ApiResponse<MessageDTO>> response = restTemplate.exchange(
//                    url,
//                    HttpMethod.POST,
//                    requestEntity,
//                    new ParameterizedTypeReference<>() {}
//            );
//            if (response.getBody() == null) {
//                throw new RuntimeException("Message service returned null response");
//            }
//            return ApiResponse.success(response.getBody());
//        }
    }
    @GetMapping("/get-messages/{conversationId}")
    public ApiResponse<?> getMessage(
            @PathVariable UUID conversationId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("Authorization") String authHeader
    ) {
        if (conversationService.findConversationById(conversationId) == null) {
            throw new RuntimeException("Conversation not found");
        }
        Conversation conversation = conversationService.findConversationById(conversationId);
        if (conversation.getType().equals("DIRECT")) {
            String url = messageServiceUrl + "/messages/get-messages/one-to-one/";
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-User-Id", userId);
            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);
            ResponseEntity<ApiResponse<List<MessageResponse>>> response = restTemplate.exchange(
                    url + conversationId,
                    HttpMethod.GET,
                    requestEntity,
                    new ParameterizedTypeReference<>() {}
            );
            return ApiResponse.success(response.getBody());
        } else {
            String url = messageServiceUrl + "/messages/get-messages/";
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-User-Id", userId);
            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);
            ResponseEntity<ApiResponse<List<MessageResponse>>> response = restTemplate.exchange(
                    url + conversationId,
                    HttpMethod.GET,
                    requestEntity,
                    new ParameterizedTypeReference<>() {}
            );
            return ApiResponse.success(response.getBody());
        }
    }
    @GetMapping("/read/all/message/by/userId-and-conversationId/{conversationId}")
    public ApiResponse<?> readAllMessageByConversationId(@RequestHeader("X-User-Id") String userId, @PathVariable UUID conversationId, @RequestHeader("Authorization") String authHeader) {
        String url = messageServiceUrl + "/messages/read/all/message/by/userId-and-conversationId/";
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(HttpHeaders.AUTHORIZATION,authHeader);
        HttpEntity<String> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<?> response = restTemplate.exchange(
                url + conversationId,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<>() {}
        );
        Conversation conversation = conversationService.findConversationById(conversationId);
        if (conversation == null) {
            throw new RuntimeException("Conversation not found");
        }
        List<MemberDTO> members = null;
        UserOneToOneDTO userOneToOneDTO = null;
        if (conversation.getType().equals("DIRECT")) {
            userOneToOneDTO = conversationService.findOneToOneUser(conversation.getId(), UUID.fromString(userId), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        } else {
            members = conversationService.findAllMemberByConversationId(conversation.getId(), authHeader, restTemplate, messageServiceUrl + "/auth/users/");
        }
        MessageReadEvent messageReadEvent = new MessageReadEvent();
        messageReadEvent.setMembers(members);
        messageReadEvent.setUserOneToOneDTO(userOneToOneDTO);
        messageReadEvent.setConversationType(conversation.getType());
        messageReadEvent.setConversationId(conversationId);
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.MESSAGE_READ,
                messageReadEvent
        );
        return ApiResponse.success(response);
    }
    @GetMapping("/get/summary/user/{conversationId}")
    public ApiResponse<UserSummaryDTO> getSummaryUser(@PathVariable("conversationId") UUID conversationId, @RequestHeader("Authorization") String authHeader,
                                                      @RequestHeader("X-User-Id") String userId) {
        Conversation conversation = conversationService.findConversationById(conversationId);
        DirectConversation directConversation = directConversationService.findByConversationId(conversationId).stream().findFirst().orElse(null);
        if (directConversation == null) {
            throw new RuntimeException("Direct conversation not found");
        }
        UUID summaryUserId = null;
        if (directConversation.getUser1Id().equals(UUID.fromString(userId))) {
            summaryUserId = directConversation.getUser2Id();
        } else {
            summaryUserId = directConversation.getUser1Id();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId);
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<ApiResponse<UserInfor>> response = restTemplate.exchange(
                messageServiceUrl + "/auth/users/" + summaryUserId,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<>() {}
        );
        UserSummaryDTO userSummaryDTO = new UserSummaryDTO(
                summaryUserId,
                response.getBody().data().name(),
                response.getBody().data().avatar()
        );
        return ApiResponse.success(userSummaryDTO);

    }
}
