package com.zmy.classbuddy.mapper;

import com.zmy.classbuddy.entity.TextbookEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TextbookMapper {

    List<TextbookEntity> selectAll();

    Optional<TextbookEntity> selectById(@Param("id") Long id);

    int insert(TextbookEntity entity);

    int updateById(TextbookEntity entity);

    default TextbookEntity save(TextbookEntity entity) {
        if (entity.getId() == null) insert(entity); else updateById(entity);
        return entity;
    }
}
