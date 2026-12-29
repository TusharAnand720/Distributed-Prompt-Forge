package com.promptforge.intelligence_service.client;

import com.promptforge.common_lib.dto.FileTreeDTO;
import com.promptforge.common_lib.enums.Permission;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "workspace-service", path = "/workspace", url = "${WORKSPACE_SERVICE_URI:}")
public interface WorkspaceClient {

    @GetMapping("/internal/v1/projects/{projectId}/files/tree")
    FileTreeDTO getFileTree(@PathVariable("projectId") Long projectId,
                            @RequestHeader("X-Acting-User-Id") Long userId);

    @GetMapping("/internal/v1/projects/{projectId}/files/content")
    String getFileContent(@PathVariable("projectId") Long projectId, @RequestParam("path") String path,
                          @RequestHeader("X-Acting-User-Id") Long userId);

    @GetMapping("internal/v1/projects/{projectId}/permission/check")
    boolean checkPermission(@PathVariable Long projectId, @RequestParam Permission permission,
                            @RequestHeader("X-Acting-User-Id") Long userId);
}
