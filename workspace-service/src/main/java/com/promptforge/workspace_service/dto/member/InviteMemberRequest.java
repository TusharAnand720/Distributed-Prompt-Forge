package com.promptforge.workspace_service.dto.member;

import com.promptforge.common_lib.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InviteMemberRequest(
        @Email
        @NotBlank
        String username,

        @NotNull
        Role role) {
}
