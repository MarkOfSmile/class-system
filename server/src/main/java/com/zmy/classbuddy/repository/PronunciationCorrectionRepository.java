package com.zmy.classbuddy.repository;

import com.zmy.classbuddy.entity.PronunciationCorrectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PronunciationCorrectionRepository extends JpaRepository<PronunciationCorrectionEntity, Long> {

    @Query("select c from PronunciationCorrectionEntity c where c.recordId in :recordIds order by c.round asc, c.createdAt asc")
    List<PronunciationCorrectionEntity> findByRecordIds(@Param("recordIds") Collection<Long> recordIds);
}
