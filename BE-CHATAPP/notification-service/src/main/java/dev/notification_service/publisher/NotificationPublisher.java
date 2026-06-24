package dev.notification_service.publisher;

import dev.notification_service.config.RabbitConfig;
import dev.notification_service.dto.NotificationCreatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class NotificationPublisher {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void publishNotificationCreated(NotificationCreatedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.ROUTING_NOTIFICATION_CREATED,
                event
        );
    }
}
