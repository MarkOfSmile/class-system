package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.WeeklyReportEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Mapper
public interface WeeklyReportMapper {

    Optional<WeeklyReportEntity> selectByClassAndWeek(@Param("classId") Long classId,
                                                      @Param("weekStart") LocalDate weekStart);

    Optional<WeeklyReportEntity> selectById(@Param("id") Long id);

    List<WeeklyReportEntity> findByClass(@Param("classId") Long classId);

    List<WeeklyReportEntity> findByStatus(@Param("status") String status);

    int insert(WeeklyReportEntity entity);

    int updateById(WeeklyReportEntity entity);

    default WeeklyReportEntity save(WeeklyReportEntity entity) {
        if (entity.getId() == null) insert(entity); else updateById(entity);
        return entity;
    }
}
