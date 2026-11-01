package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.Post;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PostsMapper extends BaseMapper<Post> {
}
