package com.backendtraining.registration.service;

import com.backendtraining.registration.config.KafkaTopicConfig;
import com.backendtraining.registration.event.UserRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class RegistrationEventPublisher {
    private static final Logger logger = LoggerFactory.getLogger(RegistrationEventPublisher.class);

    private final KafkaTemplate<String, UserRegisteredEvent> kafkaTemplate;

    public RegistrationEventPublisher(KafkaTemplate<String, UserRegisteredEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(UserRegisteredEvent event) {
        kafkaTemplate.send(KafkaTopicConfig.USER_REGISTERED_TOPIC, event.eventId(), event)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        logger.error("Could not publish user.registered event {}", event.eventId(), error);
                    } else {
                        logger.info("Published user.registered event {} to partition {}", event.eventId(),
                                result.getRecordMetadata().partition());
                    }
                });
    }
}