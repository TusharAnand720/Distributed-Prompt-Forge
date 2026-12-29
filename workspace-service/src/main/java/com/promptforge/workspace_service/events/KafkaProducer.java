package com.promptforge.workspace_service.events;

import com.promptforge.common_lib.event.FileStoreResponseEvent;
import com.promptforge.common_lib.event.FileStoredRequestEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final StringRedisTemplate redisTemplate;

    public void produceFileStorageResponseEvent(FileStoredRequestEvent requestEvent, boolean success, String message) {
        FileStoreResponseEvent responseEvent = FileStoreResponseEvent.builder()
                .idempotencyKey(requestEvent.idempotencyKey())
                .projectId(requestEvent.projectId())
                .success(success)
                .errorMessage(message)
                .build();
        kafkaTemplate.send("file-storage-response-event", "project-" + requestEvent.projectId(), responseEvent);
        redisTemplate.opsForValue().set("file-storage-idempotency:" + requestEvent.idempotencyKey(), String.valueOf(requestEvent.projectId()), Duration.ofMillis(600000));
    }
}
