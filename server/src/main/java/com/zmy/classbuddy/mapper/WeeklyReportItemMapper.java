package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.WeeklyReportItemEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Mapper
public interface WeeklyReportItemMapper {

    List<WeeklyReportItemEntity> findByReport(@Param("reportId") Long reportId);

    List<WeeklyReportItemEntity> findByReportIds(@Param("reportIds") Collection<Long> reportIds);

    Optional<WeeklyReportItemEntity> selectByReportAndStudent(@Param("reportId") Long reportId,
                                                             @Param("studentId") Long studentId);

    int insert(WeeklyReportItemEntity entity);

    int updateById(WeeklyReportItemEntity entity);

    default WeeklyReportItemEntity save(WeeklyReportItemEntity entity) {
        if (entity.getId() == null) insert(entity); else updateById(entity);
        return entity;
    }
}
