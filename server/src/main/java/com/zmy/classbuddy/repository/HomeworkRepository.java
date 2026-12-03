package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.HomeworkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface HomeworkRepository extends JpaRepository<HomeworkEntity, Long> {

    @Query("select h from HomeworkEntity h where h.classId in :classIds order by h.createdAt desc")
    List<HomeworkEntity> findByClassIds(@Param("classIds") Collection<Long> classIds);

    @Query("select h from HomeworkEntity h where h.classId in :classIds and h.status = :status order by h.createdAt desc")
    List<HomeworkEntity> findByClassIdsAndStatus(@Param("classIds") Collection<Long> classIds,
                                                 @Param("status") String status);

    long countByClassIdInAndStatus(Collection<Long> classIds, String status);
}
