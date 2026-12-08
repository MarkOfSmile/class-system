package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.HomeworkSubmissionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** homework_submissions 表数据访问，SQL 见 resources/mapper/HomeworkSubmissionMapper.xml。 */
@Mapper
public interface HomeworkSubmissionMapper {

    Optional<HomeworkSubmissionEntity> selectById(@Param("id") Long id);

    Optional<HomeworkSubmissionEntity> findByHomeworkAndStudent(@Param("homeworkId") Long homeworkId,
                                                                @Param("studentId") Long studentId);

    List<HomeworkSubmissionEntity> findByHomework(@Param("homeworkId") Long homeworkId);

    long countByHomeworkIdsAndStatus(@Param("homeworkIds") Collection<Long> homeworkIds,
                                     @Param("status") String status);

    /** 学生本人在一批作业里已提交的份数，排除被覆盖的记录。 */
    long countSubmittedByStudent(@Param("homeworkIds") Collection<Long> homeworkIds,
                                 @Param("studentId") Long studentId);

    int insert(HomeworkSubmissionEntity entity);

    int updateById(HomeworkSubmissionEntity entity);

    default HomeworkSubmissionEntity save(HomeworkSubmissionEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
