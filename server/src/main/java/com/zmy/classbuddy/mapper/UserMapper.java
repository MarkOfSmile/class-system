package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** users 表数据访问，SQL 见 resources/mapper/UserMapper.xml。 */
@Mapper
public interface UserMapper {

    Optional<UserEntity> selectById(@Param("id") Long id);

    List<UserEntity> selectByIds(@Param("ids") Collection<Long> ids);

    Optional<UserEntity> selectByOpenid(@Param("openid") String openid);

    Optional<UserEntity> selectByUsername(@Param("username") String username);

    Optional<UserEntity> selectByPhone(@Param("phone") String phone);

    int insert(UserEntity entity);

    /** 只更新可变列，created_at 不参与更新。 */
    int updateById(UserEntity entity);

    /** 主键为空走 insert，否则 updateById；调用方无需关心插入还是更新。 */
    default UserEntity save(UserEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
