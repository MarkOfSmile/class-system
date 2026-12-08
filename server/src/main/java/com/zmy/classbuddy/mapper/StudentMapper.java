package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.StudentEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/** students 表数据访问，SQL 见 resources/mapper/StudentMapper.xml。 */
@Mapper
public interface StudentMapper {

    Optional<StudentEntity> selectById(@Param("id") Long id);

    Optional<StudentEntity> findByUserId(@Param("userId") Long userId);

    long countByClassIdAndStatus(@Param("classId") Long classId, @Param("status") String status);

    List<StudentEntity> findActiveByClass(@Param("classId") Long classId, @Param("status") String status);

    int insert(StudentEntity entity);

    int updateById(StudentEntity entity);

    default StudentEntity save(StudentEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
