package com.promptforge.account_service.events;

import com.promptforge.common_lib.event.UserSignupEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void produceUserSignupEvent(Long userId) {
        UserSignupEvent signupEvent = UserSignupEvent.builder().userId(userId).build();
        kafkaTemplate.send("user-signup-event", "userId-" + userId, signupEvent);
    }
}
