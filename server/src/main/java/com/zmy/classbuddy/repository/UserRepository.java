package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByOpenid(String openid);

    Optional<UserEntity> findByPhone(String phone);
}
