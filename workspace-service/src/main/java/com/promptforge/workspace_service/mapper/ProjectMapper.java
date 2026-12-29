package com.promptforge.workspace_service.mapper;

import com.promptforge.workspace_service.dto.project.ProjectResponse;
import com.promptforge.workspace_service.dto.project.ProjectSummaryResponse;
import com.promptforge.workspace_service.entity.Project;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProjectMapper {

    ProjectResponse toProjectResponse(Project project);

    ProjectSummaryResponse toProjectSummaryResponse(Project project);
}
