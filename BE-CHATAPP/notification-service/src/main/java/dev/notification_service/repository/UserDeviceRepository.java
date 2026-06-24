package dev.notification_service.repository;

import dev.notification_service.entity.UserDevice;

import java.util.List;

public interface UserDeviceRepository {
    List<UserDevice> findByUserId(String userId);
    void save(UserDevice userDevice);
    void deleteById(String deviceId);
    UserDevice findById(String deviceId);
}
