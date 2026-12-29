package com.promptforge.workspace_service.service;


import com.promptforge.common_lib.enums.Permission;
import com.promptforge.workspace_service.dto.project.ProjectRequest;
import com.promptforge.workspace_service.dto.project.ProjectResponse;
import com.promptforge.workspace_service.dto.project.ProjectSummaryResponse;

import java.util.List;

public interface ProjectService {
    List<ProjectSummaryResponse> getUserProjects();

    ProjectResponse getUserProjectById(Long id);

    ProjectResponse createProject(ProjectRequest projectRequest, Long userId);

    ProjectResponse updateProject(Long id, ProjectRequest projectRequest);

    void deleteProject(Long id);

    boolean hasPermission(Long projectId, Permission projectPermission);
}
