package com.promptforge.common_lib.event;

import lombok.Builder;

@Builder
public record FileStoredRequestEvent(
        String idempotencyKey,
        Long projectId,
        String filePath,
        String content,
        Long userId
) {
}
