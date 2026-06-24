package dev.chatservice.lisener;

import dev.chatservice.dto.MemberDTO;
import dev.chatservice.event.MessageReadEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class MessageReadLisener {

    private static final String DESTINATION = "/queue/notifications";

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @RabbitListener(queues = "storage.message.read")
    public void handle(MessageReadEvent event) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "MESSAGE_READ");
        payload.put("conversationId",
                event.getConversationId() != null ? event.getConversationId().toString() : "");

        if ("DIRECT".equals(event.getConversationType()) && event.getUserOneToOneDTO() != null) {
            messagingTemplate.convertAndSendToUser(
                    event.getUserOneToOneDTO().id().toString(), DESTINATION, payload);
        } else if (event.getMembers() != null) {
            for (UUID id : event.getMembers().stream().map(MemberDTO::id).toList()) {
                messagingTemplate.convertAndSendToUser(id.toString(), DESTINATION, payload);
            }
        }
    }
}
