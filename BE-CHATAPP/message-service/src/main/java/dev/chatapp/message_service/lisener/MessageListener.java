package dev.chatapp.message_service.lisener;

import dev.chatapp.message_service.dto.MessageCreatedEvent;
import dev.chatapp.message_service.dto.SendMessageDTO;
import dev.chatapp.message_service.service.MessageService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

@Service
public class MessageListener {
    @Autowired
    private MessageService messageService;
    @Value("${message.service.url}")
    private String messageServiceUrl;
    @RabbitListener(queues = "storage.message.created")
    public void handle(MessageCreatedEvent event) {
        SendMessageDTO request = new SendMessageDTO(
                event.conversationId(),
                event.replyToMessageId(),
                event.messageType(),
                event.content()
        );
        if (event.conversationType().equals("DIRECT")) {
            messageService.createMessageOneToOne(request, event.senderId(), event.userOneToOneDTO());
        } else {
            messageService.createMessageGroup(request, event.senderId(), event.members());
        }
    }
}
