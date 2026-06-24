package dev.chatservice.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class UserStatusService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    private final long ONLINE_THRESHOLD = 5 * 60 * 1000; // 5 phút

    public void markOnline(String userId) {
        String key = "user:" + userId + ":lastSeen";
        redisTemplate.opsForValue().set(key, String.valueOf(System.currentTimeMillis()));
    }

    public void markOffline(String userId) {
        // Set last seen to 10 minutes ago so isOnline() returns false immediately
        String key = "user:" + userId + ":lastSeen";
        redisTemplate.opsForValue().set(key, String.valueOf(System.currentTimeMillis() - 10 * 60 * 1000));
    }

    // Gọi khi user ping
    public void updateLastSeen(String userId) {
        String key = "user:" + userId + ":lastSeen";
        redisTemplate.opsForValue().set(key, String.valueOf(System.currentTimeMillis()));
    }

    // Kiểm tra online
    public boolean isOnline(String userId) {
        String key = "user:" + userId + ":lastSeen";
        String lastSeenStr = redisTemplate.opsForValue().get(key);
        if (lastSeenStr == null) return false;

        long lastSeen = Long.parseLong(lastSeenStr);
        return System.currentTimeMillis() - lastSeen <= ONLINE_THRESHOLD;
    }

    // Lấy thời gian online/offline
    public String getLastSeen(String userId) {
        String key = "user:" + userId + ":lastSeen";
        String lastSeenStr = redisTemplate.opsForValue().get(key);
        if (lastSeenStr == null) return "Offline";

        long lastSeen = Long.parseLong(lastSeenStr);
        long diffMinutes = (System.currentTimeMillis() - lastSeen) / 60000;

        if (diffMinutes <= 5) return "Online";
        else return diffMinutes + " phút trước";
    }
}
