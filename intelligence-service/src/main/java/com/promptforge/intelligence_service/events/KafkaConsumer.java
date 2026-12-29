package com.promptforge.intelligence_service.events;

import com.promptforge.common_lib.enums.ChatEventStatus;
import com.promptforge.common_lib.event.FileStoreResponseEvent;
import com.promptforge.intelligence_service.repository.ChatEventRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaConsumer {

    private final ChatEventRepository chatEventRepository;

    private final StringRedisTemplate redisTemplate;

    private final KafkaProducer kafkaProducer;

    private final String FileStorageResponseEvent = "file-storage-response-event";

    @Transactional
    @KafkaListener(topics = FileStorageResponseEvent, groupId = "intelligence-service-group")
    public void consumeFileStorageResponseEvent(FileStoreResponseEvent responseEvent) {
        chatEventRepository.findByIdempotencyKey(responseEvent.idempotencyKey())
                .ifPresent(chatEvent -> {
                    if (!ChatEventStatus.PENDING.equals(chatEvent.getStatus())) {
                        log.info("Already performed action on idempotency:{}", responseEvent.idempotencyKey());
                        return;
                    }
                    if (responseEvent.success()) {
                        log.info("Idempotency {} Confirmed", responseEvent.idempotencyKey());
                        chatEvent.setStatus(ChatEventStatus.CONFIRMED);
                    } else {
                        log.info("Idempotency {} Failed", responseEvent.idempotencyKey());
                        chatEvent.setStatus(ChatEventStatus.FAILED);
                    }
                    chatEventRepository.save(chatEvent);
                });
    }
}
