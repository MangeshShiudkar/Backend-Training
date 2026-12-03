package com.backendtraining.registration.api;

import com.backendtraining.registration.event.UserRegisteredEvent;
import com.backendtraining.registration.service.RegistrationEventPublisher;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RegistrationController {
    private final RegistrationEventPublisher eventPublisher;

    public RegistrationController(RegistrationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @PostMapping("/register")
    public ResponseEntity<RegistrationAccepted> register(@Valid @RequestBody UserRegistrationRequest request) {
        UserRegisteredEvent event = new UserRegisteredEvent(
                Objects.requireNonNull(UUID.randomUUID().toString()),
                request.name().trim(),
                request.email().trim(),
                Instant.now()
        );

        eventPublisher.publish(event);

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new RegistrationAccepted(
                        event.eventId(),
                        "accepted",
                        "Registration received. Welcome and audit services are processing it."
                ));
    }
}