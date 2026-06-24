package dev.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "chat.events";

    public static final String ROUTING_MESSAGE_CREATED = "message.created";
    public static final String ROUTING_NOTIFICATION_CREATED = "notification.created";

    public static final String QUEUE_MESSAGE_CREATED = "notification.message.created";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue queueMessageCreated() {
        return new Queue(QUEUE_MESSAGE_CREATED);
    }

    @Bean
    public Binding bindingMessageCreated(Queue queueMessageCreated, TopicExchange exchange) {
        return BindingBuilder
                .bind(queueMessageCreated)
                .to(exchange)
                .with(ROUTING_MESSAGE_CREATED);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}
