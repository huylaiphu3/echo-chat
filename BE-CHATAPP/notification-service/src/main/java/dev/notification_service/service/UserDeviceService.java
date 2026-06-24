package dev.notification_service.service;

import dev.notification_service.entity.UserDevice;

import java.util.List;
import java.util.UUID;

public interface UserDeviceService {
    List<UserDevice> findByUserId(String userId);
    void save(UserDevice userDevice);
    void deleteById(String deviceId);
    UserDevice findById(String deviceId, UUID userId);
}
