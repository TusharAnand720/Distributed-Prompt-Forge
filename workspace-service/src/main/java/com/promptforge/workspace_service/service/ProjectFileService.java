package com.promptforge.workspace_service.service;


import com.promptforge.common_lib.dto.FileTreeDTO;
import com.promptforge.workspace_service.dto.project.FileContentResponse;

public interface ProjectFileService {

    FileTreeDTO getFileTree(Long projectId);

    FileContentResponse getFileContent(Long projectId, String path);

    void saveFile(Long projectId, String filePath, String fileContent);
}
