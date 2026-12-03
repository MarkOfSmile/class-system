package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.CheckinRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CheckinRecordRepository extends JpaRepository<CheckinRecordEntity, Long> {

    @Query("select r from CheckinRecordEntity r where r.taskId = :taskId order by r.checkinDate desc, r.round desc")
    List<CheckinRecordEntity> findByTask(@Param("taskId") Long taskId);

    @Query("select r from CheckinRecordEntity r where r.taskId = :taskId and r.checkinDate = :date order by r.checkinDate desc, r.round desc")
    List<CheckinRecordEntity> findByTaskAndDate(@Param("taskId") Long taskId, @Param("date") LocalDate date);

    @Query("select r from CheckinRecordEntity r where r.taskId = :taskId and r.studentId = :studentId and r.checkinDate = :date order by r.round asc")
    List<CheckinRecordEntity> findChain(@Param("taskId") Long taskId,
                                        @Param("studentId") Long studentId,
                                        @Param("date") LocalDate date);

    @Query("select r from CheckinRecordEntity r where r.taskId = :taskId and r.studentId = :studentId and r.checkinDate = :date and r.round = :round")
    Optional<CheckinRecordEntity> findByKey(@Param("taskId") Long taskId,
                                            @Param("studentId") Long studentId,
                                            @Param("date") LocalDate date,
                                            @Param("round") Integer round);

    @Query("select r from CheckinRecordEntity r where r.taskId in :taskIds and r.checkinDate between :start and :end")
    List<CheckinRecordEntity> findWeekly(@Param("taskIds") Collection<Long> taskIds,
                                         @Param("start") LocalDate start,
                                         @Param("end") LocalDate end);

    @Query("select count(r) from CheckinRecordEntity r where r.taskId in :taskIds "
            + "and r.checkinDate = :date and r.status <> 'superseded'")
    long countEffectiveByDate(@Param("taskIds") Collection<Long> taskIds, @Param("date") LocalDate date);

    @Query("select count(r) from CheckinRecordEntity r where r.taskId in :taskIds "
            + "and r.checkinDate between :start and :end and r.status <> 'superseded'")
    long countEffectiveBetween(@Param("taskIds") Collection<Long> taskIds,
                               @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("select distinct r.checkinDate from CheckinRecordEntity r where r.taskId in :taskIds "
            + "and r.studentId = :studentId and r.checkinDate between :start and :end "
            + "and r.status <> 'superseded'")
    List<LocalDate> findEffectiveDatesByStudent(@Param("taskIds") Collection<Long> taskIds,
                                                @Param("studentId") Long studentId,
                                                @Param("start") LocalDate start,
                                                @Param("end") LocalDate end);
}
