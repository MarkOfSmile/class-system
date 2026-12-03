package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.HomeworkSubmissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HomeworkSubmissionRepository extends JpaRepository<HomeworkSubmissionEntity, Long> {

    @Query("select s from HomeworkSubmissionEntity s where s.homeworkId = :homeworkId and s.studentId = :studentId")
    Optional<HomeworkSubmissionEntity> findByHomeworkAndStudent(@Param("homeworkId") Long homeworkId,
                                                                 @Param("studentId") Long studentId);

    @Query("select s from HomeworkSubmissionEntity s where s.homeworkId = :homeworkId order by s.submittedAt desc")
    List<HomeworkSubmissionEntity> findByHomework(@Param("homeworkId") Long homeworkId);
}
