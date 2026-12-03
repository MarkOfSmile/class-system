package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.ClassEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassRepository extends JpaRepository<ClassEntity, Long> {
}
