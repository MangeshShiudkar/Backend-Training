package com.backendtraining.registration.event;

import java.time.Instant;
import org.springframework.lang.NonNull;

public record UserRegisteredEvent(
        @NonNull String eventId,
        String name,
        String email,
        Instant registeredAt
) {
}