package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@TableName("post_rag_sync")
public class PostRagSync {
    @TableId(value = "post_id", type = IdType.INPUT)
    private Long postId;

    @TableField("content_hash")
    private String contentHash;
}