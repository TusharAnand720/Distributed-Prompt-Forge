package com.promptforge.intelligence_service.dto.chat;

import com.promptforge.common_lib.enums.MessageRole;
import com.promptforge.intelligence_service.entity.ChatEvent;
import com.promptforge.intelligence_service.entity.ChatSession;

import java.time.Instant;
import java.util.List;

public record ChatResponse(
        Long id,
        ChatSession chatSession,
        MessageRole role,
        List<ChatEvent> events,
        String content,
        Integer tokenUsed,
        Instant createdAt) {
}
