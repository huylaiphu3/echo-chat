package dev.notification_service.service;

import dev.notification_service.dto.CreateNotificationDTO;
import dev.notification_service.dto.SendNotiDTO;
import dev.notification_service.entity.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationService {
    List<Notification> findByUserId(UUID userId);
    List<Notification> findByUserIdPaged(UUID userId, int page, int size);
    long countUnread(UUID userId);
    void save(Notification notification);
    void deleteById(UUID notificationId);
    Notification findById(UUID notificationId);
    List<Notification> readAll(UUID userId);
    Notification readById(UUID notificationId);
    Notification create(SendNotiDTO request);
    Notification createForUser(CreateNotificationDTO request);
}
