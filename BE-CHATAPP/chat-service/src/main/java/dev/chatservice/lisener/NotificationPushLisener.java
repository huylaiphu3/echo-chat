package dev.chatservice.lisener;

import dev.chatservice.configs.RabbitConfig;
import dev.chatservice.dto.NotificationCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationPushLisener {

    private static final Logger log = LoggerFactory.getLogger(NotificationPushLisener.class);
    private static final String DESTINATION = "/queue/notifications";

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @RabbitListener(queues = RabbitConfig.QUEUE_NOTIFICATION_PUSH)
    public void handle(NotificationCreatedEvent event) {
        if (event == null || event.userId() == null) {
            log.warn("Received invalid NotificationCreatedEvent: {}", event);
            return;
        }
        messagingTemplate.convertAndSendToUser(
                event.userId().toString(),
                DESTINATION,
                event
        );
    }
}
