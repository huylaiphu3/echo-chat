package dev.chatapp.message_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "chat.events";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue queueSendMessage() {
        return new Queue("storage.message.created");
    }
    @Bean
    public Queue queueReadMessage() {
        return new Queue("storage.message.read");
    }
    @Bean
    public Binding bindingSendMessage(Queue queueSendMessage, TopicExchange exchange) {
        return BindingBuilder
                .bind(queueSendMessage)
                .to(exchange)
                .with("message.created");
    }
    @Bean
    public Binding bindingReadMessage(Queue queueReadMessage, TopicExchange exchange) {
        return BindingBuilder
                .bind(queueReadMessage)
                .to(exchange)
                .with("message.read");
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
