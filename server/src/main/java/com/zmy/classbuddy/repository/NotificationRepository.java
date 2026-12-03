package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    @Query("select n from NotificationEntity n where n.userId = :userId order by n.createdAt desc")
    List<NotificationEntity> findByUser(@Param("userId") Long userId);

    @Query("select n from NotificationEntity n where n.userId = :userId and n.read = false order by n.createdAt desc")
    List<NotificationEntity> findUnreadByUser(@Param("userId") Long userId);

    Optional<NotificationEntity> findByUserIdAndId(Long userId, Long id);

    @Modifying
    @Query("update NotificationEntity n set n.read = true where n.userId = :userId and n.read = false")
    int markAllRead(@Param("userId") Long userId);

    @Query("select count(n) from NotificationEntity n where n.userId = :userId and n.read = false")
    long countUnreadByUser(@Param("userId") Long userId);
}
