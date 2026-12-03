package com.backendtraining.registration.consumer;

import com.backendtraining.registration.config.KafkaTopicConfig;
import com.backendtraining.registration.event.UserRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AuditConsumer {
    private static final Logger logger = LoggerFactory.getLogger(AuditConsumer.class);

    @KafkaListener(topics = KafkaTopicConfig.USER_REGISTERED_TOPIC, groupId = "registration-audit-service")
    public void onUserRegistered(UserRegisteredEvent event) {
        logger.info("Logging: New user signed up at {} (event {})", event.registeredAt(), event.eventId());
    }
}