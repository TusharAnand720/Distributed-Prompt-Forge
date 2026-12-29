package com.promptforge.workspace_service.events;

import com.promptforge.common_lib.event.FileStoredRequestEvent;
import com.promptforge.common_lib.event.UserSignupEvent;
import com.promptforge.workspace_service.dto.project.ProjectRequest;
import com.promptforge.workspace_service.service.ProjectService;
import com.promptforge.workspace_service.service.impl.ProjectFileServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaConsumer {

    private final ProjectFileServiceImpl projectFileService;
    private final ProjectService projectService;
    private final StringRedisTemplate redisTemplate;

    private final KafkaProducer kafkaProducer;

    private final String FileStorageRequestEvent = "file-storage-request-event";
    private final String UserSignupEvent = "user-signup-event";

    @KafkaListener(topics = UserSignupEvent)
    public void consumeUserSignupEvent(UserSignupEvent userSignupEvent) {
        log.info("Consumed " + UserSignupEvent + " for userId:{}", userSignupEvent.userId());
        ProjectRequest projectRequest = new ProjectRequest("1st Project");
        projectService.createProject(projectRequest, userSignupEvent.userId());
    }

    @KafkaListener(topics = FileStorageRequestEvent, groupId = "workspace-service-group")
    public void consumeFileStorageRequestEvent(FileStoredRequestEvent requestEvent) {

        String val = redisTemplate.opsForValue().get("file-storage-idempotency:" + requestEvent.idempotencyKey());

        if (val != null && Long.parseLong(val) == requestEvent.projectId()) {
            log.info("Already performed action on idempotency:{}", requestEvent.idempotencyKey());
            kafkaProducer.produceFileStorageResponseEvent(requestEvent, true, null);
            return;
        }

        try {
            projectFileService.saveFile(requestEvent.projectId(), requestEvent.filePath(), requestEvent.content());
            kafkaProducer.produceFileStorageResponseEvent(requestEvent, true, null);
        } catch (Exception e) {
            kafkaProducer.produceFileStorageResponseEvent(requestEvent, false, e.getMessage());
        }
    }
}
