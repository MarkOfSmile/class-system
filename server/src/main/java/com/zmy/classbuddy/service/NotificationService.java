package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.dto.NotificationDtos;
import com.zmy.classbuddy.entity.NotificationEntity;
import com.zmy.classbuddy.mapper.NotificationMapper;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;

    public NotificationService(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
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
        notificationMapper.save(entity);
    }

    @Transactional
    public NotificationDtos.NotificationResponse read(AuthUser user, Long id) {
        NotificationEntity entity = notificationMapper.findByUserIdAndId(user.id(), id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "通知不存在"));
        entity.setRead(true);
        return NotificationDtos.NotificationResponse.from(notificationMapper.save(entity));
    }

    @Transactional
    public int readAll(AuthUser user) {
        return notificationMapper.markAllRead(user.id());
    }

    @Transactional(readOnly = true)
    public NotificationDtos.NotificationListResponse list(AuthUser user, boolean unreadOnly) {
        List<NotificationEntity> entities = unreadOnly
                ? notificationMapper.findUnreadByUser(user.id())
                : notificationMapper.findByUser(user.id());
        List<NotificationDtos.NotificationResponse> items = entities.stream()
                .map(NotificationDtos.NotificationResponse::from)
                .toList();
        long unreadCount = notificationMapper.countUnreadByUser(user.id());
        return new NotificationDtos.NotificationListResponse(unreadCount, items);
    }
}
