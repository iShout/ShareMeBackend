package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.PostImages;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PostImagesMapper extends BaseMapper<PostImages> {
    @Insert("""
            INSERT INTO post_images (
                id,
                post_id,
                storage_path,
                width,
                height,
                sort_order,
                created_at
            )
            VALUES (
                #{id},
                #{postId},
                #{storagePath},
                #{width},
                #{height},
                #{sortOrder},
                #{createdAt}
            )
            """)
    int insertWithId(PostImages image);
}
