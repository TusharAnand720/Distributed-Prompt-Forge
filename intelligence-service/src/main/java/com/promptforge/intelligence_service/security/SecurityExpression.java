package com.promptforge.intelligence_service.security;

import com.promptforge.common_lib.enums.Permission;
import com.promptforge.common_lib.security.AuthUtil;
import com.promptforge.intelligence_service.client.WorkspaceClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component("security")
@RequiredArgsConstructor
@Slf4j
public class SecurityExpression {

    private final WorkspaceClient workspaceClient;
    private final AuthUtil authUtil;

    private boolean hasPermission(Long projectId, Permission projectPermission) {
        Long userId = authUtil.getCurrentUserId();
        try {
            return workspaceClient.checkPermission(projectId, projectPermission, userId);
        } catch (FeignException.Unauthorized e) {
            log.error("Invalid or Expired internal JWT, Caused: {} ", e.getMessage());
            return false;
        } catch (FeignException e) {
            log.error("Workspace's internal API Failed during permission check, Caused: {}", e.getMessage());
            return false;
        }
    }

    public boolean canViewProject(Long projectId) {
        return hasPermission(projectId, Permission.VIEW);
    }

    public boolean canEditProject(Long projectId) {
        return hasPermission(projectId, Permission.EDIT);
    }

    public boolean canDeleteProject(Long projectId) {
        return hasPermission(projectId, Permission.DELETE);
    }

    public boolean canViewMembers(Long projectId) {
        return hasPermission(projectId, Permission.VIEW_MEMBERS);

    }

    public boolean canManageMembers(Long projectId) {
        return hasPermission(projectId, Permission.MANAGE_MEMBERS);
    }

}
