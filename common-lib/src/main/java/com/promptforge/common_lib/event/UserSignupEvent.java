package com.promptforge.common_lib.event;

import lombok.Builder;

@Builder
public record UserSignupEvent(Long userId) {
}
