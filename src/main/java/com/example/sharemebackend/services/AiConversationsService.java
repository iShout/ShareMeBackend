package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.aiConversations.*;
import com.example.sharemebackend.entity.AiConversations;
import com.example.sharemebackend.mappers.AiConversationsMapper;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class AiConversationsService {
    private final AiConversationsMapper aiConversationsMapper;
    private final CurrentUserProvider currentUserProvider;
    private static final DateTimeFormatter CREATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public AiConversationsService(
            AiConversationsMapper aiConversationsMapper,
            CurrentUserProvider currentUserProvider
    ) {
        this.aiConversationsMapper = aiConversationsMapper;
        this.currentUserProvider = currentUserProvider;
    }


    //创建新的chat
    public NewChatResponse newChat(NewChatRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();

        AiConversations newChat = new AiConversations(
                request.id(),
                currentUser.id(),
                request.title(),
                now,
                now
        );
        try {
            int row = aiConversationsMapper.insert(newChat);

            if (row != 1) {
                throw new IllegalStateException("创建新会话失败。");
            }
        } catch (DuplicateKeyException e) {
            throw new DuplicateKeyException("重复conversation ID", e);
        }


        return new NewChatResponse(
                newChat.getId(),
                newChat.getUserId(),
                newChat.getTitle(),
                newChat.getCreatedAt().format(CREATED_AT_FORMAT)
        );
    }

    // 修改chat的title
    public String updateConversationTitle(UpdateChatTitleRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();

        int updatedRow = aiConversationsMapper.update(new LambdaUpdateWrapper<AiConversations>()
                .eq(AiConversations::getId, request.id())
                .eq(AiConversations::getUserId, currentUser.id())
                .set(AiConversations::getTitle, request.title())
                .set(AiConversations::getUpdatedAt, now)
        );

        if (updatedRow != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"更新title失败");
        }
        return request.id();
    }

    // 获取conversation list
    public PageResponse<ConversationListItem> getConversationList(ConversationListRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        Page<AiConversations> page = new Page<>(request.page(), request.size());

        List<AiConversations> conversations = aiConversationsMapper.selectList(page, new LambdaQueryWrapper<AiConversations>()
                .eq(AiConversations::getUserId, currentUser.id())
                .orderByDesc(AiConversations::getUpdatedAt)
                .orderByAsc(AiConversations::getId)
        );
        List<ConversationListItem> conversationResponseItem = new ArrayList<>();
        for (AiConversations conversation : conversations) {
           conversationResponseItem.add(new ConversationListItem(conversation.getId(),conversation.getTitle()));
        }

        return new PageResponse<>(
                conversationResponseItem,
                page.getSize(),
                page.getCurrent(),
                page.getTotal(),
                page.getPages()
        );
    }

}
