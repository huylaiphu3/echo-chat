package dev.notification_service.service;

import dev.notification_service.entity.NotificationOutbox;
import dev.notification_service.repository.NotificationOutboxRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class NotificationOutboxServiceImpl implements NotificationOutboxService {
    @Autowired
    private NotificationOutboxRepository notificationOutboxRepository;
    @Override
    public NotificationOutbox save(NotificationOutbox entity) {
        return notificationOutboxRepository.save(entity);
    }

    @Override
    public List<NotificationOutbox> findAllByStatus(String status) {
        return notificationOutboxRepository.findAllByStatus(status);
    }
}
