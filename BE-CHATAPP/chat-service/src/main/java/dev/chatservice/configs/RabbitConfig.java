package dev.chatservice.configs;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "chat.events";

    public static final String MESSAGE_CREATED = "message.created";
    public static final String MESSAGE_READ = "message.read";
    public static final String CREATE_CONVERSATION = "create.conversation";
    public static final String NOTIFICATION_CREATED = "notification.created";

    public static final String QUEUE_CREATE_CONVERSATION = "queue_conversation.create";
    public static final String QUEUE_STORAGE = "storage.message.created";
    public static final String QUEUE_STORAGE_READ = "storage.message.read";
    public static final String QUEUE_NOTIFICATION = "notification.message.created";
    public static final String QUEUE_CHAT = "chat.message.dispatch";
    public static final String QUEUE_NOTIFICATION_PUSH = "chat.notification.push";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }
    @Bean
    public Queue storageQueue() {
        return new Queue(QUEUE_STORAGE);
    }
    @Bean
    public Queue notificationQueue() {
        return new Queue(QUEUE_NOTIFICATION);
    }

    @Bean
    public Queue chatQueue() {
        return new Queue(QUEUE_CHAT);
    }

    @Bean
    public Queue conversationQueue() {
        return new Queue(QUEUE_CREATE_CONVERSATION);
    }

    @Bean
    public Queue storageReadQueue() {
        return new Queue(QUEUE_STORAGE_READ);
    }

    @Bean
    public Queue notificationPushQueue() {
        return new Queue(QUEUE_NOTIFICATION_PUSH);
    }

    @Bean
    public Binding storageReadBinding() {
        return BindingBuilder
                .bind(storageReadQueue())
                .to(exchange())
                .with(MESSAGE_READ);
    }
    @Bean
    public Binding storageBinding(Queue storageQueue, TopicExchange exchange) {
        return BindingBuilder
                .bind(storageQueue)
                .to(exchange)
                .with(MESSAGE_CREATED);
    }

    @Bean
    public Binding notificationBinding(Queue notificationQueue, TopicExchange exchange) {
        return BindingBuilder
                .bind(notificationQueue)
                .to(exchange)
                .with(MESSAGE_CREATED);
    }

    @Bean
    public Binding chatBinding(Queue chatQueue, TopicExchange exchange) {
        return BindingBuilder
                .bind(chatQueue)
                .to(exchange)
                .with(MESSAGE_CREATED);
    }

    @Bean
    public Binding conversationBinding(Queue conversationQueue, TopicExchange exchange) {
        return BindingBuilder
                .bind(conversationQueue)
                .to(exchange)
                .with(CREATE_CONVERSATION);
    }

    @Bean
    public Binding notificationPushBinding(Queue notificationPushQueue, TopicExchange exchange) {
        return BindingBuilder
                .bind(notificationPushQueue)
                .to(exchange)
                .with(NOTIFICATION_CREATED);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitJsonTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(messageConverter());
        return rabbitTemplate;
    }
}
