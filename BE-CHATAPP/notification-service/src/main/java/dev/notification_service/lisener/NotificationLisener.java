package dev.notification_service.lisener;

import dev.notification_service.dto.CreateNotificationDTO;
import dev.notification_service.dto.MemberDTO;
import dev.notification_service.dto.MessageCreatedEvent;
import dev.notification_service.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class NotificationLisener {

    private static final Logger log = LoggerFactory.getLogger(NotificationLisener.class);

    private static final String TYPE_NEW_MESSAGE = "NEW_MESSAGE";
    private static final String REFERENCE_CONVERSATION = "CONVERSATION";
    private static final int CONTENT_PREVIEW_LIMIT = 120;

    @Autowired
    private NotificationService notificationService;

    @RabbitListener(queues = "notification.message.created")
    public void handleMessageCreated(MessageCreatedEvent event) {
        if (event == null || event.conversationId() == null) {
            log.warn("Received invalid MessageCreatedEvent: {}", event);
            return;
        }

        String title = buildTitle(event);
        String content = buildContentPreview(event);

        if ("DIRECT".equalsIgnoreCase(event.conversationType())) {
            UUID receiverId = event.userOneToOneDTO() != null ? event.userOneToOneDTO().id() : null;
            if (receiverId == null || receiverId.equals(event.senderId())) {
                return;
            }
            createNoti(receiverId, title, content, event.conversationId());
            return;
        }

        if (event.members() == null) {
            return;
        }
        for (MemberDTO member : event.members()) {
            if (member.id() == null || member.id().equals(event.senderId())) {
                continue;
            }
            createNoti(member.id(), title, content, event.conversationId());
        }
    }

    private void createNoti(UUID userId, String title, String content, UUID conversationId) {
        try {
            notificationService.createForUser(new CreateNotificationDTO(
                    userId,
                    TYPE_NEW_MESSAGE,
                    title,
                    content,
                    REFERENCE_CONVERSATION,
                    conversationId
            ));
        } catch (Exception ex) {
            log.error("Failed to create notification for user {}: {}", userId, ex.getMessage(), ex);
        }
    }

    private String buildTitle(MessageCreatedEvent event) {
        if ("DIRECT".equalsIgnoreCase(event.conversationType())) {
            return "Tin nhắn mới";
        }
        return "Tin nhắn nhóm mới";
    }

    private String buildContentPreview(MessageCreatedEvent event) {
        String messageType = event.messageType() == null ? "TEXT" : event.messageType().toUpperCase();
        switch (messageType) {
            case "IMAGE":
                return "Đã gửi một hình ảnh";
            case "VIDEO":
                return "Đã gửi một video";
            case "FILE":
                return "Đã gửi một tệp đính kèm";
            case "AUDIO":
                return "Đã gửi một tin nhắn thoại";
            default:
                String raw = event.content() == null ? "" : event.content().trim();
                if (raw.isEmpty()) {
                    return "Đã gửi một tin nhắn";
                }
                return raw.length() > CONTENT_PREVIEW_LIMIT
                        ? raw.substring(0, CONTENT_PREVIEW_LIMIT) + "..."
                        : raw;
        }
    }
}
