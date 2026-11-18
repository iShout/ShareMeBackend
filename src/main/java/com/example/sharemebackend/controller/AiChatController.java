package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.aiConversations.*;
import com.example.sharemebackend.mappers.AiConversationsMapper;
import com.example.sharemebackend.services.AiConversationsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/aiChat")
public class AiChatController {
    private final AiConversationsService aiConversationsService;
    public AiChatController(
            AiConversationsService aiConversationsService
    ){
        this.aiConversationsService = aiConversationsService;
    }

    @PostMapping("/newChat")
    public NewChatResponse newChat(
            @Valid
            @RequestBody
            NewChatRequest request
    ){
        return aiConversationsService.newChat(request);
    }

    @PutMapping("/updateTitle")
    public String updateChatTitle(
            @Valid
            @RequestBody
            UpdateChatTitleRequest request
    ){
        return aiConversationsService.updateConversationTitle(request);
    }

    @GetMapping("/chatList")
    public PageResponse<ConversationListItem> getChatList(
            @Valid
            ConversationListRequest request
    ){
        return aiConversationsService.getConversationList(request);
    }

}
