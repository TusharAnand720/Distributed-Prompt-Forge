package com.promptforge.workspace_service.service.impl;

import com.promptforge.common_lib.dto.FileNode;
import com.promptforge.common_lib.dto.FileTreeDTO;
import com.promptforge.common_lib.error.ResourceNotFoundException;
import com.promptforge.common_lib.security.AuthUtil;
import com.promptforge.workspace_service.dto.project.FileContentResponse;
import com.promptforge.workspace_service.entity.Project;
import com.promptforge.workspace_service.entity.ProjectFile;
import com.promptforge.workspace_service.mapper.ProjectFileMapper;
import com.promptforge.workspace_service.repository.ProjectFileRepository;
import com.promptforge.workspace_service.repository.ProjectRepository;
import com.promptforge.workspace_service.service.ProjectFileService;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProjectFileServiceImpl implements ProjectFileService {

    private static final String BUCKET_NAME = "projects";

    private final ProjectRepository projectRepository;
    private final ProjectFileRepository projectFileRepository;

    private final MinioClient minioClient;

    private final ProjectFileMapper projectFileMapper;

    private final AuthUtil authUtil;

    @Value("${minio.project-bucket}")
    String projectBucket;

    @Override
    @PreAuthorize("@security.canViewProject(#projectId)")
    public FileTreeDTO getFileTree(Long projectId) {
        List<ProjectFile> projectFileList = projectFileRepository.findByProjectId(projectId);
        List<FileNode> projectFileNodes = projectFileMapper.toListOfFileNode(projectFileList);
        return new FileTreeDTO(projectFileNodes);
    }

    @Override
    @PreAuthorize("@security.canViewProject(#projectId)")
    public FileContentResponse getFileContent(Long projectId, String path) {
        String objectName = projectId + "/" + path;
        try {
            InputStream is = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(BUCKET_NAME)
                            .object(objectName)
                            .build());

            String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return new FileContentResponse(path, content);

        } catch (Exception e) {
            log.error("Failed to get file content for projectId: {}, path: {}", projectId, path, e);
            throw new RuntimeException("Failed to get file content", e);
        }
    }

    @Override
    public void saveFile(Long projectId, String filePath, String fileContent) {

        log.info("Saving file for projectId: {}, path: {}", projectId, filePath);

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("project", projectId.toString()));

        String cleanPath = filePath.startsWith("/") ? filePath.substring(1) : filePath;
        String objectKey = projectId + "/" + cleanPath;

        try {
            byte[] contentBytes = fileContent.getBytes(StandardCharsets.UTF_8);
            InputStream inputStream = new ByteArrayInputStream(contentBytes);

            // Saving file content into MinIO
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(projectBucket)
                            .object(objectKey)
                            .stream(inputStream, contentBytes.length, -1)
                            .contentType(determineContentType(cleanPath))
                            .build());

            // Saving File metadata into DB
            ProjectFile projectFile = projectFileRepository.findByProjectIdAndPath(projectId, cleanPath)
                    .orElseGet(() -> ProjectFile.builder()
                            .project(project)
                            .path(cleanPath)
                            .minioObjectKey(objectKey)
                            .createdAt(Instant.now())
                            .build());

            projectFile.setUpdatedAt(Instant.now());
            projectFileRepository.save(projectFile);
        } catch (Exception e) {
            String info = "Failed to save file , Caused " + e.getMessage();
            log.error("{}, {}/{}", info, projectId, cleanPath);
            throw new RuntimeException(info, e);
        }
    }

    private String determineContentType(String path) {
        String type = URLConnection.guessContentTypeFromName(path);
        if (type != null) {
            return type;
        }
        if (path.endsWith(".jsx") || path.endsWith(".ts") || path.endsWith(".tsx")) {
            return "text/javascript";
        }
        if (path.endsWith(".json")) {
            return "application/json";
        }
        if (path.endsWith(".css")) {
            return "text/css";
        }
        return "text/plain";
    }

}
