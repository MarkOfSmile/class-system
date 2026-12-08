package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.ClassEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** classes 表数据访问，SQL 见 resources/mapper/ClassMapper.xml。 */
@Mapper
public interface ClassMapper {

    List<ClassEntity> selectAll();

    List<ClassEntity> selectByIds(@Param("ids") Collection<Long> ids);

    int insert(ClassEntity entity);

    int updateById(ClassEntity entity);

    default ClassEntity save(ClassEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
