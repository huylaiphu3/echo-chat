package dev.chatservice.controller;

import dev.chatservice.service.UserStatusService;
import dev.echochatcommon.api.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/redis")
public class ApiRedisController {

    @Autowired
    private UserStatusService userStatusService;

    @PostMapping("/ping")
    public ApiResponse<String> ping(@RequestHeader("X-User-Id") String userId) {
        userStatusService.updateLastSeen(userId);
        return ApiResponse.success("Pong from Redis!");
    }


}
