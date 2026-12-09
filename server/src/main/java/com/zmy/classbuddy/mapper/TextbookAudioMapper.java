package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.TextbookAudioEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Mapper
public interface TextbookAudioMapper {

    List<TextbookAudioEntity> findByUnit(@Param("unitId") Long unitId);

    List<TextbookAudioEntity> findByUnitIds(@Param("unitIds") Collection<Long> unitIds);

    Optional<TextbookAudioEntity> selectById(@Param("id") Long id);

    /** 是否被作业/打卡任务引用，删除前校验。 */
    int countReferences(@Param("id") Long id);

    int insert(TextbookAudioEntity entity);

    int updateById(TextbookAudioEntity entity);

    default TextbookAudioEntity save(TextbookAudioEntity entity) {
        if (entity.getId() == null) insert(entity); else updateById(entity);
        return entity;
    }
}
