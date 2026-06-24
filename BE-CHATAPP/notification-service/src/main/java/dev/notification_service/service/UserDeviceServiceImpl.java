package dev.notification_service.service;

import dev.notification_service.entity.UserDevice;
import dev.notification_service.repository.UserDeviceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class UserDeviceServiceImpl implements UserDeviceService {
    @Autowired
    private UserDeviceRepository userDeviceRepository;
    @Override
    public List<UserDevice> findByUserId(String userId) {
        return userDeviceRepository.findByUserId(userId);
    }

    @Override
    public void save(UserDevice userDevice) {
        userDeviceRepository.save(userDevice);
    }

    @Override
    public void deleteById(String deviceId) {
        userDeviceRepository.deleteById(deviceId);
    }

    @Override
    public UserDevice findById(String deviceId, UUID userId) {
        return null;
    }


}
