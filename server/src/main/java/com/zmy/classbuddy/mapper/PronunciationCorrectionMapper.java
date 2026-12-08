package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.PronunciationCorrectionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** pronunciation_corrections 表数据访问，SQL 见 resources/mapper/PronunciationCorrectionMapper.xml。 */
@Mapper
public interface PronunciationCorrectionMapper {

    List<PronunciationCorrectionEntity> findByRecordIds(@Param("recordIds") Collection<Long> recordIds);

    int insert(PronunciationCorrectionEntity entity);

    int updateById(PronunciationCorrectionEntity entity);

    default PronunciationCorrectionEntity save(PronunciationCorrectionEntity entity) {
        if (entity.getId() == null) {
            insert(entity);
        } else {
            updateById(entity);
        }
        return entity;
    }
}
