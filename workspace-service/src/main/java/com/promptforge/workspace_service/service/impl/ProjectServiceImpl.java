package com.promptforge.workspace_service.service.impl;

import com.promptforge.common_lib.dto.UserDto;
import com.promptforge.common_lib.enums.Permission;
import com.promptforge.common_lib.enums.Role;
import com.promptforge.common_lib.error.ResourceNotFoundException;
import com.promptforge.common_lib.security.AuthUtil;
import com.promptforge.workspace_service.client.AccountClient;
import com.promptforge.workspace_service.dto.project.ProjectRequest;
import com.promptforge.workspace_service.dto.project.ProjectResponse;
import com.promptforge.workspace_service.dto.project.ProjectSummaryResponse;
import com.promptforge.workspace_service.entity.Project;
import com.promptforge.workspace_service.entity.ProjectMember;
import com.promptforge.workspace_service.entity.ProjectMemberId;
import com.promptforge.workspace_service.mapper.ProjectMapper;
import com.promptforge.workspace_service.repository.ProjectMemberRepository;
import com.promptforge.workspace_service.repository.ProjectRepository;
import com.promptforge.workspace_service.security.SecurityExpression;
import com.promptforge.workspace_service.service.ProjectService;
import com.promptforge.workspace_service.service.ProjectTemplateService;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@Transactional
public class ProjectServiceImpl implements ProjectService {

    ProjectRepository projectRepository;
    ProjectMemberRepository projectMemberRepository;

    ProjectMapper projectMapper;

    AuthUtil authUtil;

    ProjectTemplateService projectTemplateService;

    AccountClient accountClient;

    SecurityExpression securityExpression;

    @Override
    public List<ProjectSummaryResponse> getUserProjects() {
        Long userId = authUtil.getCurrentUserId();
        Set<List<Integer>> uniquePairs = new HashSet<>();
        return projectRepository.findAllAccessibleByUser(userId).stream()
                .map(projectMapper::toProjectSummaryResponse)
                .toList();
    }

    @Override
    @PreAuthorize("@security.canViewProject(#projectId)")
    public ProjectResponse getUserProjectById(Long projectId) {
        Long userId = authUtil.getCurrentUserId();
        Project project = getAccessibleProjectById(projectId, userId);
        return projectMapper.toProjectResponse(project);
    }

    @Override
    public ProjectResponse createProject(ProjectRequest projectRequest, Long userId) {

        Long finalUserId = userId == null ? authUtil.getCurrentUserId() : userId;
        UserDto owner = accountClient.getUserByUserId(finalUserId).orElseThrow(
                () -> new ResourceNotFoundException("User", finalUserId.toString())
        );

        Project project = Project.builder()
                .name(projectRequest.name())
                .build();
        project = projectRepository.save(project);

        ProjectMemberId projectMemberId = new ProjectMemberId(project.getId(), owner.id());
        ProjectMember projectMember = ProjectMember.builder()
                .id(projectMemberId)
                .projectRole(Role.OWNER)
                .project(project)
                .acceptedAt(Instant.now())
                .invitedAt(Instant.now())
                .build();
        projectMemberRepository.save(projectMember);

        projectTemplateService.initializeProjectTemplate(project.getId());

        return projectMapper.toProjectResponse(project);
    }

    @Override
    @PreAuthorize("@security.canEditProject(#projectId)")
    public ProjectResponse updateProject(Long projectId, ProjectRequest projectRequest) {
        Long userId = authUtil.getCurrentUserId();
        Project project = getAccessibleProjectById(projectId, userId);
        project.setName(projectRequest.name());
        project = projectRepository.save(project);
        return projectMapper.toProjectResponse(project);
    }

    @Override
    @PreAuthorize("@security.canDeleteProject(#projectId)")
    public void deleteProject(Long projectId) {
        Long userId = authUtil.getCurrentUserId();
        Project project = getAccessibleProjectById(projectId, userId);
        project.setIsActive(false);
        project.setDeletedAt(Instant.now());
        projectRepository.save(project);
    }

    @Override
    public boolean hasPermission(Long projectId, Permission projectPermission) {
        return securityExpression.hasPermission(projectId, projectPermission);
    }

    // === Internal Functions ===

    private Project getAccessibleProjectById(Long projectId, Long userId) {
        return projectRepository.findAccessibleProjectById(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("projectId-userId", projectId + "-" + userId));
    }

    private Long getCurrentUserId(Long userId) {
        return userId == null ? authUtil.getCurrentUserId() : userId;
    }
}
