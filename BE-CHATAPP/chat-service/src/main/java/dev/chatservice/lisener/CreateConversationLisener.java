package dev.chatservice.lisener;

import dev.chatservice.dto.MemberDTO;
import dev.chatservice.event.MessageReadEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class CreateConversationLisener {

    private static final String DESTINATION = "/queue/notifications";

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @RabbitListener(queues = "queue_conversation.create")
    public void handle(MessageReadEvent event) {
        Map<String, Object> payload = Map.of("type", "NEW_CONVERSATION");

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
