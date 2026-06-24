package dev.chatservice.publisher;

import dev.chatservice.dto.MessageCreatedEvent;
import dev.chatservice.event.DirectMessageCreatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DirectMessageEventPublisher {
    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;
    private final String routingKey;

    public DirectMessageEventPublisher(
            @Qualifier("rabbitJsonTemplate") RabbitTemplate rabbitTemplate,
            @Value("${rabbitmq.exchange}") String exchangeName,
            @Value("${rabbitmq.routing-key}") String routingKey
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
    }

    public void publish(MessageCreatedEvent event) {
        rabbitTemplate.convertAndSend(exchangeName, routingKey, event);
    }


}
