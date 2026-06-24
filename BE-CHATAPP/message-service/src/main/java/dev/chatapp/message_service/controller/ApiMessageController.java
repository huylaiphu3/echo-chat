package dev.chatapp.message_service.controller;

import dev.chatapp.message_service.dto.MessageResponse;
import dev.chatapp.message_service.dto.MessageSummaryResponse;
import dev.chatapp.message_service.entity.Message_Receipt;
import dev.chatapp.message_service.service.MessageService;
import dev.echochatcommon.api.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/messages")
public class ApiMessageController {
    private final RestTemplate restTemplate;
    @Autowired
    private MessageService messageService;
    @Value("${message.service.url}")
    private String messageServiceUrl;
    public ApiMessageController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

//    @PostMapping("/send/message")
//    public ApiResponse<?> sendMessage(@RequestHeader("X-User-Id") String userId, @RequestBody SendMessageDTO request,@RequestHeader("Authorization") String authHeader) {
//        String url = messageServiceUrl + "/chat/get/member/";
//       return ApiResponse.success(messageService.createMessageGroup(request, UUID.fromString(userId), authHeader, url, restTemplate));
//    }
//    @PostMapping("/send/message/one-to-one")
//    public ApiResponse<?> sendMessageOneToOne(@RequestHeader("X-User-Id") String userId, @RequestBody SendMessageDTO request,@RequestHeader("Authorization") String authHeader) {
//        String url = messageServiceUrl + "/chat/get/user/one-to-one/";
//        return ApiResponse.success(messageService.createMessageOneToOne(request, UUID.fromString(userId), authHeader, url, restTemplate));
//    }
    @PostMapping("/summary")
    public List<MessageSummaryResponse> getConversationSummary(
            @RequestBody List<UUID> conversationIds,
            @RequestHeader("X-User-Id") String userId
    ) {
        return messageService.getSummary(conversationIds, UUID.fromString(userId));
    }
    @GetMapping({"/conversations/{conversationId}", "/get-messages/{conversationId}"})
    public ApiResponse<List<MessageResponse>> getMessage(
            @PathVariable UUID conversationId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("Authorization") String authHeader
    ) {
        String url = messageServiceUrl + "/chat/get/member/";
        return ApiResponse.success(messageService.getMessagesByConversationIdForUser(conversationId, UUID.fromString(userId), authHeader, url, restTemplate, messageServiceUrl));
    }

    @GetMapping({"/conversations/{conversationId}/direct", "/get-messages/one-to-one/{conversationId}"})
    public ApiResponse<List<MessageResponse>> getMessageOneToOne(
            @PathVariable UUID conversationId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("Authorization") String authHeader
    ) {
        String url = messageServiceUrl + "/chat/get/summary/user/";
        return ApiResponse.success(messageService.getMessagesByConversationIdForOneToOne(conversationId, UUID.fromString(userId), authHeader, url, restTemplate, messageServiceUrl));
    }

    @GetMapping({"/conversations/{conversationId}/read-all", "/read/all/message/by/userId-and-conversationId/{conversationId}"})
    public ApiResponse<List<Message_Receipt>> readAllMessageByConversationId(@RequestHeader("X-User-Id") String userId, @PathVariable UUID conversationId) {
        return ApiResponse.success(messageService.readAllMessageByUserIdAndConversationId(UUID.fromString(userId), conversationId));
    }
}
