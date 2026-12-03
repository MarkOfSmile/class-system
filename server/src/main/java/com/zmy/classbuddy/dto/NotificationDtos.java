package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.entity.NotificationEntity;

import java.time.LocalDateTime;
import java.util.List;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(Long id, String type, String title, String content,
                                       Boolean read, LocalDateTime createdAt) {
        public static NotificationResponse from(NotificationEntity entity) {
            return new NotificationResponse(entity.getId(), entity.getType(), entity.getTitle(),
                    entity.getContent(), entity.getRead(), entity.getCreatedAt());
        }
    }

    public record ReadAllResponse(int updatedCount) {
    }

    public record NotificationListResponse(long unreadCount, List<NotificationResponse> items) {
    }
}
