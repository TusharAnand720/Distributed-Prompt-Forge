package com.promptforge.intelligence_service.dto.chat;

public record ChatRequest(
        String message,
        Long projectId) {
}
