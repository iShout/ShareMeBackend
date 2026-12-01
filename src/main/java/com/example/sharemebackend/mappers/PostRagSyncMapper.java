package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.PostRagSync;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PostRagSyncMapper extends BaseMapper<PostRagSync> {
    @Insert("""
            INSERT INTO post_rag_sync (post_id, content_hash)
            VALUES (
                #{postId},
                #{contentHash,jdbcType=CHAR}
            )
            ON DUPLICATE KEY UPDATE
                content_hash = #{contentHash,jdbcType=CHAR}
            """)
    int saveState(
            @Param("postId") long postId,
            @Param("contentHash") String contentHash
    );

    @Select("""
            SELECT s.post_id
            FROM post_rag_sync s
            LEFT JOIN posts p ON p.id = s.post_id
            WHERE p.id IS NULL
              AND s.post_id > #{afterPostId}
            ORDER BY s.post_id ASC
            LIMIT 100
            """)
    List<Long> findOrphanedPostIdsAfter(
            @Param("afterPostId") long afterPostId
    );
}
