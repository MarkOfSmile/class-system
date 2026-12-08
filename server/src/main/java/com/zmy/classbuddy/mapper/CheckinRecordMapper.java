package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.CheckinRecordEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** checkin_records 表数据访问，SQL 见 resources/mapper/CheckinRecordMapper.xml。 */
@Mapper
public interface CheckinRecordMapper {

    Optional<CheckinRecordEntity> selectById(@Param("id") Long id);

    List<CheckinRecordEntity> findByTask(@Param("taskId") Long taskId);

    List<CheckinRecordEntity> findByTaskAndDate(@Param("taskId") Long taskId,
                                                @Param("date") LocalDate date);

    /** 同一任务 + 学生 + 日期下的全部重录轮次，按轮次升序。 */
    List<CheckinRecordEntity> findChain(@Param("taskId") Long taskId,
                                        @Param("studentId") Long studentId,
                                        @Param("date") LocalDate date);

    /** 唯一键 (task_id, student_id, checkin_date, round) 对应的单条记录。 */
    Optional<CheckinRecordEntity> findByKey(@Param("taskId") Long taskId,
                                            @Param("studentId") Long studentId,
                                            @Param("date") LocalDate date,
                                            @Param("round") Integer round);

    List<CheckinRecordEntity> findWeekly(@Param("taskIds") Collection<Long> taskIds,
                                         @Param("start") LocalDate start,
                                         @Param("end") LocalDate end);

    long countEffectiveByDate(@Param("taskIds") Collection<Long> taskIds,
                              @Param("date") LocalDate date);

    long countEffectiveBetween(@Param("taskIds") Collection<Long> taskIds,
                               @Param("start") LocalDate start,
                               @Param("end") LocalDate end);

    /** 某学生在区间内有有效打卡的日期（去重），用于计算连续打卡天数。 */
    List<LocalDate> findEffectiveDatesByStudent(@Param("taskIds") Collection<Long> taskIds,
                                                @Param("studentId") Long studentId,
                                                @Param("start") LocalDate start,
                                                @Param("end") LocalDate end);

    int insert(CheckinRecordEntity entity);

    int updateById(CheckinRecordEntity entity);

    default CheckinRecordEntity save(CheckinRecordEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
