package dev.notification_service.repository;

import dev.notification_service.entity.NotificationOutbox;

import java.util.List;

public interface NotificationOutboxRepository {
    NotificationOutbox save(NotificationOutbox entity);
    List<NotificationOutbox> findAllByStatus(String status);
}
