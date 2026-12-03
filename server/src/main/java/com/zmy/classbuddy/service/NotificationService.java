package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.dto.NotificationDtos;
import com.zmy.classbuddy.entity.NotificationEntity;
import com.zmy.classbuddy.repository.NotificationRepository;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(Long userId, String type, String title, String content) {
        NotificationEntity entity = new NotificationEntity();
        entity.setUserId(userId);
        entity.setType(type);
        entity.setTitle(title);
        entity.setContent(content);
        entity.setRead(false);
        entity.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(entity);
    }

    @Transactional
    public NotificationDtos.NotificationResponse read(AuthUser user, Long id) {
        NotificationEntity entity = notificationRepository.findByUserIdAndId(user.id(), id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "通知不存在"));
        entity.setRead(true);
        return NotificationDtos.NotificationResponse.from(notificationRepository.save(entity));
    }

    @Transactional
    public int readAll(AuthUser user) {
        return notificationRepository.markAllRead(user.id());
    }

    @Transactional(readOnly = true)
    public NotificationDtos.NotificationListResponse list(AuthUser user, boolean unreadOnly) {
        List<NotificationEntity> entities = unreadOnly
                ? notificationRepository.findUnreadByUser(user.id())
                : notificationRepository.findByUser(user.id());
        List<NotificationDtos.NotificationResponse> items = entities.stream()
                .map(NotificationDtos.NotificationResponse::from)
                .toList();
        long unreadCount = notificationRepository.countUnreadByUser(user.id());
        return new NotificationDtos.NotificationListResponse(unreadCount, items);
    }
}
