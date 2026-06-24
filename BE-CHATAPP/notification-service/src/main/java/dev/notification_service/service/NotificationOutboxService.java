package dev.notification_service.service;

import dev.notification_service.entity.NotificationOutbox;

import java.util.List;

public interface NotificationOutboxService {
    NotificationOutbox save(NotificationOutbox entity);
    List<NotificationOutbox> findAllByStatus(String status);
}
