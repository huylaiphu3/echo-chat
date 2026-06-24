package dev.notification_service.repository;

import dev.notification_service.entity.NotificationOutbox;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
@Repository
@Transactional
public class NotificationOutboxRepositoryImpl implements NotificationOutboxRepository {

    @PersistenceContext
    private EntityManager em;
    @Override
    public NotificationOutbox save(NotificationOutbox entity) {
            if (entity.getId() == null) {
                em.persist(entity);
                return entity;
            } else {
                return em.merge(entity);
            }
    }

    @Override
    public List<NotificationOutbox> findAllByStatus(String status) {
        return em.createQuery("SELECT o FROM NotificationOutbox o WHERE o.status = :status", NotificationOutbox.class)
                .setParameter("status", status)
                .getResultList();
    }
}
