package com.promptforge.workspace_service.controller;

import com.promptforge.common_lib.dto.FileTreeDTO;
import com.promptforge.workspace_service.dto.project.FileContentResponse;
import com.promptforge.workspace_service.service.ProjectFileService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/projects/{projectId}/files")
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class FileController {

    ProjectFileService fileService;

    @GetMapping("/tree")
    public ResponseEntity<FileTreeDTO> getFileTree(@PathVariable Long projectId) {
        return ResponseEntity.ok(fileService.getFileTree(projectId));
    }

    @GetMapping("{*path}")
    public ResponseEntity<FileContentResponse> getFile(@PathVariable Long projectId, @PathVariable String path) {
        return ResponseEntity.ok(fileService.getFileContent(projectId, path));
    }
}
