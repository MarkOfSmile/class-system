package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.NotificationEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/** notifications 表数据访问，SQL 见 resources/mapper/NotificationMapper.xml。 */
@Mapper
public interface NotificationMapper {

    List<NotificationEntity> findByUser(@Param("userId") Long userId);

    List<NotificationEntity> findUnreadByUser(@Param("userId") Long userId);

    Optional<NotificationEntity> findByUserIdAndId(@Param("userId") Long userId, @Param("id") Long id);

    /** 批量置为已读，返回更新行数。 */
    int markAllRead(@Param("userId") Long userId);

    long countUnreadByUser(@Param("userId") Long userId);

    int insert(NotificationEntity entity);

    int updateById(NotificationEntity entity);

    default NotificationEntity save(NotificationEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
