package com.promptforge.workspace_service.dto.member;

import com.promptforge.common_lib.enums.Role;

import java.time.Instant;

public record MemberResponse(
        Long userId,
//        String username,
//        String name,
//        String avatarUrl,
        Role projectRole,
        Instant invitedAt) {

}
