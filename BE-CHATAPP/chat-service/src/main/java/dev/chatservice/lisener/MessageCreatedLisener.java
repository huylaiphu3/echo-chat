package dev.chatservice.lisener;

import dev.chatservice.dto.MemberDTO;
import dev.chatservice.dto.MessageCreatedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class MessageCreatedLisener {

    private static final String DESTINATION = "/queue/notifications";
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @RabbitListener(queues = "chat.message.dispatch")
    public void handle(MessageCreatedEvent event) {
        String time = LocalDateTime.now(VN_ZONE).format(TIME_FMT);

        if ("DIRECT".equals(event.conversationType())) {
            Map<String, Object> payload = buildPayload(event, time, null, null);
            // Push to recipient
            messagingTemplate.convertAndSendToUser(
                    event.userOneToOneDTO().id().toString(), DESTINATION, payload);
            // Echo back to sender so FE receives it without HTTP reload
            messagingTemplate.convertAndSendToUser(
                    event.senderId().toString(), DESTINATION, payload);
        } else {
            // GROUP: find sender info from members list
            String senderName = "";
            String senderAvatar = "";
            if (event.members() != null) {
                for (MemberDTO m : event.members()) {
                    if (m.id().equals(event.senderId())) {
                        senderName = m.name() != null ? m.name() : "";
                        senderAvatar = m.avatar() != null ? m.avatar() : "";
                        break;
                    }
                }
            }
            Map<String, Object> payload = buildPayload(event, time, senderName, senderAvatar);
            if (event.members() != null) {
                for (UUID memberId : event.members().stream().map(MemberDTO::id).toList()) {
                    messagingTemplate.convertAndSendToUser(memberId.toString(), DESTINATION, payload);
                }
            }
        }
    }

    private Map<String, Object> buildPayload(MessageCreatedEvent event, String time,
                                              String senderName, String senderAvatar) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "NEW_MESSAGE");
        payload.put("conversationId", event.conversationId().toString());
        payload.put("messageId", event.messageQueueId().toString());
        payload.put("senderId", event.senderId().toString());
        payload.put("content", event.content() != null ? event.content() : "");
        payload.put("messageType", event.messageType() != null ? event.messageType() : "TEXT");
        payload.put("time", time);
        if (senderName != null) payload.put("senderName", senderName);
        if (senderAvatar != null) payload.put("senderAvatar", senderAvatar);
        return payload;
    }
}
