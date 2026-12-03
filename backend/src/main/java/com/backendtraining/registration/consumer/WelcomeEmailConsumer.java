package com.backendtraining.registration.consumer;

import com.backendtraining.registration.config.KafkaTopicConfig;
import com.backendtraining.registration.event.UserRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class WelcomeEmailConsumer {
    private static final Logger logger = LoggerFactory.getLogger(WelcomeEmailConsumer.class);

    @KafkaListener(topics = KafkaTopicConfig.USER_REGISTERED_TOPIC, groupId = "welcome-email-service")
    public void onUserRegistered(UserRegisteredEvent event) {
        logger.info("Sending Welcome Email to {} ({})", event.name(), event.email());
    }
}