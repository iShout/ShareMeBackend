package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.PostSaves;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PostSavesMapper extends BaseMapper<PostSaves> {
    @Select("""
            SELECT COUNT(*)
            FROM post_saves ps
            JOIN posts p ON ps.post_id = p.id
            WHERE p.user_id = #{userId}
            """)
    long countPostSaves(@Param("userId") Long userId);
}
