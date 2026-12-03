package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.CheckinTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CheckinTaskRepository extends JpaRepository<CheckinTaskEntity, Long> {

    @Query("select t from CheckinTaskEntity t where t.classId in :classIds order by t.createdAt desc")
    List<CheckinTaskEntity> findByClassIds(@Param("classIds") Collection<Long> classIds);

    @Query("select t from CheckinTaskEntity t where t.classId = :classId and t.status = :status")
    List<CheckinTaskEntity> findActiveByClass(@Param("classId") Long classId, @Param("status") String status);

    @Query("select t from CheckinTaskEntity t where t.classId in :classIds and t.status = :status")
    List<CheckinTaskEntity> findActiveByClassIds(@Param("classIds") Collection<Long> classIds,
                                                 @Param("status") String status);
}
