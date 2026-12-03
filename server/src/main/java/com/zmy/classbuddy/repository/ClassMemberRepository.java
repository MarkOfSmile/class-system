package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.ClassMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClassMemberRepository extends JpaRepository<ClassMemberEntity, Long> {

    @Query("select m from ClassMemberEntity m where m.userId = :userId and m.status = :status")
    List<ClassMemberEntity> findActiveByUser(@Param("userId") Long userId, @Param("status") String status);

    @Query("select m from ClassMemberEntity m where m.classId = :classId and m.status = :status")
    List<ClassMemberEntity> findActiveByClass(@Param("classId") Long classId, @Param("status") String status);

    @Query("select m from ClassMemberEntity m where m.classId = :classId and m.userId = :userId")
    Optional<ClassMemberEntity> findByClassAndUser(@Param("classId") Long classId, @Param("userId") Long userId);

    @Query("select m from ClassMemberEntity m where m.classId = :classId and m.userId = :userId and m.status = :status")
    Optional<ClassMemberEntity> findActiveByClassAndUser(@Param("classId") Long classId,
                                                         @Param("userId") Long userId,
                                                         @Param("status") String status);

    long deleteByClassIdAndUserId(Long classId, Long userId);
}
