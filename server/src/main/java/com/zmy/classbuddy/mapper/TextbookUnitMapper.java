package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.TextbookUnitEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Mapper
public interface TextbookUnitMapper {

    List<TextbookUnitEntity> findByTextbook(@Param("textbookId") Long textbookId);

    List<TextbookUnitEntity> findByTextbookIds(@Param("textbookIds") Collection<Long> textbookIds);

    Optional<TextbookUnitEntity> selectById(@Param("id") Long id);

    int insert(TextbookUnitEntity entity);

    int updateById(TextbookUnitEntity entity);

    default TextbookUnitEntity save(TextbookUnitEntity entity) {
        if (entity.getId() == null) insert(entity); else updateById(entity);
        return entity;
    }
}
