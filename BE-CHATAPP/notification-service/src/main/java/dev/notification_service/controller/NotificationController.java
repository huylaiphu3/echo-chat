package dev.notification_service.controller;

import dev.echochatcommon.api.ApiResponse;
import dev.notification_service.dto.CreateNotificationDTO;
import dev.notification_service.entity.Notification;
import dev.notification_service.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/my/noti")
    public ApiResponse<List<Notification>> getMyNotifications(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(
                notificationService.findByUserIdPaged(UUID.fromString(userId), page, size)
        );
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(notificationService.countUnread(UUID.fromString(userId)));
    }

    @PutMapping("/read/{id}")
    public ApiResponse<Notification> markAsRead(
            @PathVariable UUID id,
            @RequestHeader("X-User-Id") String userId
    ) {
        return ApiResponse.success(notificationService.readById(id));
    }

    @PutMapping("/read-all")
    public ApiResponse<List<Notification>> markAllAsRead(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(notificationService.readAll(UUID.fromString(userId)));
    }

    /**
     * TEST-ONLY endpoint — tạo noti thủ công.
     *
     * Cách dùng:
     *   1. Qua gateway (X-User-Id auto inject):
     *      POST http://localhost:8080/notifications/test/create
     *
     *   2. Trực tiếp service (không qua gateway):
     *      POST http://localhost:8085/notifications/test/create
     *      Body PHẢI có "targetUserId"
     *
     * Có thể xóa khi lên production.
     */
    @PostMapping("/test/create")
    public ApiResponse<Notification> testCreate(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestBody(required = false) TestCreateNotiRequest body
    ) {
        String title = body != null && body.title() != null ? body.title() : "Test notification";
        String content = body != null && body.content() != null ? body.content() : "Đây là noti test " + System.currentTimeMillis();
        String type = body != null && body.type() != null ? body.type() : "TEST";

        UUID targetUserId;
        if (body != null && body.targetUserId() != null) {
            targetUserId = body.targetUserId();
        } else if (userId != null) {
            targetUserId = UUID.fromString(userId);
        } else {
            throw new IllegalArgumentException(
                    "Phải có header X-User-Id hoặc field targetUserId trong body"
            );
        }

        Notification n = notificationService.createForUser(new CreateNotificationDTO(
                targetUserId,
                type,
                title,
                content,
                "TEST",
                UUID.randomUUID()
        ));
        return ApiResponse.success(n);
    }

    public record TestCreateNotiRequest(
            UUID targetUserId,
            String type,
            String title,
            String content
    ) {}
}
