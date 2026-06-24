package dev.chatservice.ws;

import dev.chatservice.service.UserStatusService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class WebSocketSessionEventListener {

    private static final String PRESENCE_TOPIC = "/topic/presence";

    @Autowired
    private UserStatusService userStatusService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handleConnect(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        if (accessor.getUser() != null) {
            String userId = accessor.getUser().getName();
            userStatusService.markOnline(userId);
            broadcastPresence(userId, "Online");
        }
    }

    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        if (accessor.getUser() != null) {
            String userId = accessor.getUser().getName();
            userStatusService.markOffline(userId);
            broadcastPresence(userId, "Offline");
        }
    }

    private void broadcastPresence(String userId, String status) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "PRESENCE");
        payload.put("userId", userId);
        payload.put("status", status);
        messagingTemplate.convertAndSend(PRESENCE_TOPIC, (Object) payload);
    }
}
