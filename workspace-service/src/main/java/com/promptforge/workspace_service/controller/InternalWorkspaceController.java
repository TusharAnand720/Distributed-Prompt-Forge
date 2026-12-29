package com.promptforge.workspace_service.controller;

import com.promptforge.common_lib.dto.FileTreeDTO;
import com.promptforge.common_lib.enums.Permission;
import com.promptforge.workspace_service.service.ProjectFileService;
import com.promptforge.workspace_service.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1")
@RequiredArgsConstructor
public class InternalWorkspaceController {

    private final ProjectService projectService;
    private final ProjectFileService projectFileService;

    @GetMapping("/projects/{projectId}/files/tree")
    public FileTreeDTO getFileTree(@PathVariable("projectId") Long projectId) {
        return projectFileService.getFileTree(projectId);
    }

    @GetMapping("/projects/{projectId}/files/content")
    public String getFileContent(@PathVariable("projectId") Long projectId, @RequestParam("path") String path) {
        return projectFileService.getFileContent(projectId, path).content();
    }

    @GetMapping("/projects/{projectId}/permission/check")
    public boolean checkPermission(@PathVariable Long projectId, @RequestParam Permission permission) {
        return projectService.hasPermission(projectId, permission);

    }

}
