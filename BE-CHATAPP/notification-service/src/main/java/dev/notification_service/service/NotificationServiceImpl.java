package dev.notification_service.service;

import dev.notification_service.dto.CreateNotificationDTO;
import dev.notification_service.dto.NotificationCreatedEvent;
import dev.notification_service.dto.SendNotiDTO;
import dev.notification_service.entity.Notification;
import dev.notification_service.publisher.NotificationPublisher;
import dev.notification_service.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationPublisher notificationPublisher;

    @Override
    public List<Notification> findByUserId(UUID userId) {
        return notificationRepository.findByUserId(userId);
    }

    @Override
    public List<Notification> findByUserIdPaged(UUID userId, int page, int size) {
        return notificationRepository.findByUserIdPaged(userId, page, size);
    }

    @Override
    public long countUnread(UUID userId) {
        return notificationRepository.countUnread(userId);
    }

    @Override
    public void save(Notification notification) {
        notificationRepository.save(notification);
    }

    @Override
    public void deleteById(UUID notificationId) {
        notificationRepository.deleteById(notificationId);
    }

    @Override
    public Notification findById(UUID notificationId) {
        return notificationRepository.findById(notificationId);
    }

    @Override
    public List<Notification> readAll(UUID userId) {
        return notificationRepository.readAll(userId);
    }

    @Override
    public Notification readById(UUID notificationId) {
        return notificationRepository.readById(notificationId);
    }

    @Override
    public Notification create(SendNotiDTO request) {
        return null;
    }

    @Override
    @Transactional
    public Notification createForUser(CreateNotificationDTO request) {
        // Không set id thủ công — để @GeneratedValue tự sinh UUID khi persist.
        // Hibernate 7.x coi entity có id đã set là "detached" và refuse persist().
        Notification notification = Notification.builder()
                .userId(request.userId())
                .type(request.type())
                .title(request.title())
                .content(request.content())
                .referenceType(request.referenceType())
                .referenceId(request.referenceId())
                .isRead(false)
                .createdAt(LocalDateTime.now())
                .build();

        notificationRepository.save(notification);

        NotificationCreatedEvent event = new NotificationCreatedEvent(
                notification.getId(),
                notification.getUserId(),
                notification.getType(),
                notification.getTitle(),
                notification.getContent(),
                notification.getReferenceType(),
                notification.getReferenceId(),
                notification.isRead(),
                notification.getCreatedAt()
        );
        notificationPublisher.publishNotificationCreated(event);

        return notification;
    }
}
