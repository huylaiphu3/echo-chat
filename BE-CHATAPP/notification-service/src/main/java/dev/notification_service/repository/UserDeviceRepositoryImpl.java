package dev.notification_service.repository;

import dev.notification_service.entity.UserDevice;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional
public class UserDeviceRepositoryImpl implements UserDeviceRepository {
    @PersistenceContext
    private EntityManager em;
    @Override
    public List<UserDevice> findByUserId(String userId) {
        String jpql = "SELECT u FROM UserDevice u WHERE u.userId = :userId";
        return em.createQuery(jpql, UserDevice.class).setParameter("userId", userId).getResultList();
    }

    @Override
    public void save(UserDevice userDevice) {
        if (userDevice.getId() == null) {
            em.persist(userDevice);
        } else {
            em.merge(userDevice);
        }
    }

    @Override
    public void deleteById(String deviceId) {
        UserDevice userDevice = em.find(UserDevice.class, deviceId);
        if (userDevice != null) {
            em.remove(userDevice);
        }
    }

    @Override
    public UserDevice findById(String deviceId) {
        return em.find(UserDevice.class, deviceId);
    }
}
