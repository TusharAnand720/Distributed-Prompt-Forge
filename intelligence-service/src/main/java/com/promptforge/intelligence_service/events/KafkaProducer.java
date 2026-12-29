package com.promptforge.intelligence_service.events;

import com.promptforge.common_lib.event.FileStoredRequestEvent;
import com.promptforge.intelligence_service.entity.ChatEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void produceFileStorageRequestEvent(Long projectId, Long userId, ChatEvent event) {
        FileStoredRequestEvent requestEvent = FileStoredRequestEvent.builder()
                .idempotencyKey(event.getIdempotencyKey())
                .projectId(projectId)
                .filePath(event.getFilePath())
                .content(event.getContent())
                .userId(userId)
                .build();
        log.info("Producing Event for saving files {}", event.getFilePath());
        kafkaTemplate.send("file-storage-request-event", "project-" + projectId, requestEvent);
    }
}
