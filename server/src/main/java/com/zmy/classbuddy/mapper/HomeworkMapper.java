package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.HomeworkEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** homework 表数据访问，SQL 见 resources/mapper/HomeworkMapper.xml。 */
@Mapper
public interface HomeworkMapper {

    Optional<HomeworkEntity> selectById(@Param("id") Long id);

    List<HomeworkEntity> findByClassIds(@Param("classIds") Collection<Long> classIds);

    List<HomeworkEntity> findByClassIdsAndStatus(@Param("classIds") Collection<Long> classIds,
                                                 @Param("status") String status);

    long countByClassIdInAndStatus(@Param("classIds") Collection<Long> classIds,
                                   @Param("status") String status);

    int insert(HomeworkEntity entity);

    int updateById(HomeworkEntity entity);

    default HomeworkEntity save(HomeworkEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
