package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.NotificationDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping("/{id}/read")
    public ApiResponse<NotificationDtos.NotificationResponse> read(@CurrentUser AuthUser user,
                                                                    @PathVariable Long id) {
        return ApiResponse.ok(notificationService.read(user, id));
    }

    @PostMapping("/read-all")
    public ApiResponse<NotificationDtos.ReadAllResponse> readAll(@CurrentUser AuthUser user) {
        return ApiResponse.ok(new NotificationDtos.ReadAllResponse(notificationService.readAll(user)));
    }

    @GetMapping
    public ApiResponse<NotificationDtos.NotificationListResponse> list(
            @CurrentUser AuthUser user,
            @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return ApiResponse.ok(notificationService.list(user, unreadOnly));
    }
}
