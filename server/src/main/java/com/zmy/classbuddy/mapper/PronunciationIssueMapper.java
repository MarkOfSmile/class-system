package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.PronunciationIssueEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Mapper
public interface PronunciationIssueMapper {

    List<PronunciationIssueEntity> findByRecord(@Param("recordId") Long recordId);

    List<PronunciationIssueEntity> findByRecordIds(@Param("recordIds") Collection<Long> recordIds);

    Optional<PronunciationIssueEntity> selectById(@Param("id") Long id);

    /** 周报聚合：某班某周、指定技能下的全部错词，联表 checkin_records + checkin_tasks。 */
    List<PronunciationIssueEntity> findWeeklyByClassAndSkill(@Param("classId") Long classId,
                                                             @Param("skill") String skill,
                                                             @Param("start") java.time.LocalDate start,
                                                             @Param("end") java.time.LocalDate end);

    int insert(PronunciationIssueEntity entity);

    int updateById(PronunciationIssueEntity entity);

    int deleteById(@Param("id") Long id);

    default PronunciationIssueEntity save(PronunciationIssueEntity entity) {
        if (entity.getId() == null) insert(entity); else updateById(entity);
        return entity;
    }
}
