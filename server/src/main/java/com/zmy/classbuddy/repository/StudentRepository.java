package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.StudentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<StudentEntity, Long> {

    Optional<StudentEntity> findByUserId(Long userId);

    long countByClassIdAndStatus(Long classId, String status);

    @Query("select s from StudentEntity s where s.classId = :classId and s.status = :status")
    List<StudentEntity> findActiveByClass(@Param("classId") Long classId, @Param("status") String status);
}
