package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.PostComments;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PostCommentsMapper extends BaseMapper<PostComments> {
}
