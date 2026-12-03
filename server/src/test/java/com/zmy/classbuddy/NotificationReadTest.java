package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.dto.NotificationDtos;
import com.zmy.classbuddy.entity.NotificationEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.NotificationRepository;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationReadTest {

    @Mock
    private NotificationRepository repository;
    private NotificationService service;
    private final AuthUser user = new AuthUser(1L, UserRole.STUDENT, "学生");

    @BeforeEach
    void setUp() {
        service = new NotificationService(repository);
    }

    @Test
    void marksOnlyOwnNotificationRead() {
        NotificationEntity entity = notification(false);
        when(repository.findByUserIdAndId(1L, 10L)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        NotificationDtos.NotificationResponse result = service.read(user, 10L);
        assertTrue(result.read());
        verify(repository).findByUserIdAndId(1L, 10L);
    }

    @Test
    void missingOrOtherUsersNotificationReturns404() {
        when(repository.findByUserIdAndId(1L, 10L)).thenReturn(Optional.empty());
        ApiException error = assertThrows(ApiException.class, () -> service.read(user, 10L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void readAllReturnsUpdatedCount() {
        when(repository.markAllRead(1L)).thenReturn(3);
        assertEquals(3, service.readAll(user));
        verify(repository).markAllRead(1L);
    }

    private NotificationEntity notification(boolean read) {
        NotificationEntity entity = new NotificationEntity();
        entity.setId(10L);
        entity.setUserId(1L);
        entity.setTitle("通知");
        entity.setRead(read);
        return entity;
    }
}
