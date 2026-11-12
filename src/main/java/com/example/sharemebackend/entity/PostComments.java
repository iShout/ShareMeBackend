package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@TableName("post_comments")
public class PostComments {
    @TableId(type = IdType.AUTO)
    private Long id;
    private long postId;
    private long userId;
    private String commentContent;
    private Long replyToCommentId;
    private Long rootCommentId;
    private LocalDateTime createdAt;
    private Boolean isDeleted;
}
