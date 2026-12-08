package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.ClassMemberEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/** class_members 表数据访问，SQL 见 resources/mapper/ClassMemberMapper.xml。 */
@Mapper
public interface ClassMemberMapper {

    List<ClassMemberEntity> findActiveByUser(@Param("userId") Long userId,
                                             @Param("status") String status);

    List<ClassMemberEntity> findActiveByClass(@Param("classId") Long classId,
                                              @Param("status") String status);

    Optional<ClassMemberEntity> findByClassAndUser(@Param("classId") Long classId,
                                                   @Param("userId") Long userId);

    Optional<ClassMemberEntity> findActiveByClassAndUser(@Param("classId") Long classId,
                                                         @Param("userId") Long userId,
                                                         @Param("status") String status);

    int insert(ClassMemberEntity entity);

    int updateById(ClassMemberEntity entity);

    default ClassMemberEntity save(ClassMemberEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }

    /** 返回受影响行数，调用方据此判断成员是否存在。 */
    long deleteByClassIdAndUserId(@Param("classId") Long classId, @Param("userId") Long userId);
}
