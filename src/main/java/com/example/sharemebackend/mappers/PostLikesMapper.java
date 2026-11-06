package com.example.sharemebackend.mappers;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.PostLikes;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PostLikesMapper extends BaseMapper<PostLikes> {
    @Select("""
            SELECT COUNT(*)
            FROM post_likes pl
            JOIN posts p ON p.id = pl.post_id
            WHERE p.user_id = #{userId}
            """)
    long countReceivedLikes(@Param("userId") Long userId);
}
