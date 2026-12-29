package com.promptforge.workspace_service.service;


import com.promptforge.workspace_service.dto.deploy.DeployResponse;

public interface DeploymentService {
    DeployResponse deploy(Long projectId);
}
