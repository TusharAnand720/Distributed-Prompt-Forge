package com.promptforge.workspace_service.dto.member;

import com.promptforge.common_lib.enums.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(
        @NotNull
        Role role) {
}
