package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.CheckinTaskEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** checkin_tasks 表数据访问，SQL 见 resources/mapper/CheckinTaskMapper.xml。 */
@Mapper
public interface CheckinTaskMapper {

    Optional<CheckinTaskEntity> selectById(@Param("id") Long id);

    List<CheckinTaskEntity> findByClassIds(@Param("classIds") Collection<Long> classIds);

    List<CheckinTaskEntity> findActiveByClass(@Param("classId") Long classId,
                                              @Param("status") String status);

    List<CheckinTaskEntity> findActiveByClassIds(@Param("classIds") Collection<Long> classIds,
                                                 @Param("status") String status);

    int insert(CheckinTaskEntity entity);

    int updateById(CheckinTaskEntity entity);

    default CheckinTaskEntity save(CheckinTaskEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
