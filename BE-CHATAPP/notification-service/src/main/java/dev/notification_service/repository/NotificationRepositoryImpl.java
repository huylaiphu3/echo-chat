package dev.notification_service.repository;

import dev.notification_service.entity.Notification;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class NotificationRepositoryImpl implements NotificationRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<Notification> findByUserId(UUID userId) {
        String hql = "SELECT n FROM Notification n WHERE n.userId = :userId ORDER BY n.createdAt DESC";
        return em.createQuery(hql, Notification.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public List<Notification> findByUserIdPaged(UUID userId, int page, int size) {
        String hql = "SELECT n FROM Notification n WHERE n.userId = :userId ORDER BY n.createdAt DESC";
        return em.createQuery(hql, Notification.class)
                .setParameter("userId", userId)
                .setFirstResult(page * size)
                .setMaxResults(size)
                .getResultList();
    }

    @Override
    public long countUnread(UUID userId) {
        String hql = "SELECT COUNT(n) FROM Notification n WHERE n.userId = :userId AND n.isRead = false";
        return em.createQuery(hql, Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }

    @Override
    public void save(Notification notification) {
        if (notification.getId() == null) {
            em.persist(notification);
        } else {
            em.merge(notification);
        }
    }

    @Override
    public void deleteById(UUID notificationId) {
            Notification notification = em.find(Notification.class, notificationId);
            if (notification != null) {
                em.remove(notification);
            }
    }

    @Override
    public Notification findById(UUID notificationId) {
        return  em.find(Notification.class, notificationId);
    }

    @Override
    public List<Notification> readAll(UUID userId) {
        String hql = "SELECT n FROM Notification n WHERE n.userId = :userId";
        Query query = em.createQuery(hql);
        query.setParameter("userId", userId);
        List<Notification> notifications = query.getResultList();
        for (Notification notification : notifications) {
            notification.setReadAt(java.time.LocalDateTime.now());
            notification.setRead(true);
            em.merge(notification);
        }
        return notifications;
    }

    @Override
    public Notification readById(UUID notificationId) {
        Notification notification = em.find(Notification.class, notificationId);
        notification.setReadAt(java.time.LocalDateTime.now());
        notification.setRead(true);
        em.merge(notification);
        return notification;
    }
}
