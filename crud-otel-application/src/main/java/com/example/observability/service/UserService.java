package com.example.observability.service;

import com.example.observability.dto.UserRequest;
import com.example.observability.dto.UserResponse;
import com.example.observability.entity.User;
import com.example.observability.exception.DuplicateEmailException;
import com.example.observability.exception.UserNotFoundException;
import com.example.observability.repository.UserRepository;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.logs.Severity;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

/**
 * Service layer that contains business logic for User operations.
 *
 * Business operations are instrumented through the OpenTelemetry API. The Java
 * Agent supplies the SDK and automatic HTTP instrumentation at runtime.
 */
@Service
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private static final AttributeKey<String> OPERATION = AttributeKey.stringKey("operation");
    private static final AttributeKey<String> STATUS = AttributeKey.stringKey("status");

    private final UserRepository userRepository;
    private final Tracer tracer;
    private final LongCounter operationCount;
    private final DoubleHistogram operationDuration;
    private final io.opentelemetry.api.logs.Logger telemetryLogger;

    public UserService(UserRepository userRepository, OpenTelemetry openTelemetry) {
        this.userRepository = userRepository;
        this.tracer = openTelemetry.getTracer(UserService.class.getName());
        this.telemetryLogger = openTelemetry.getLogsBridge().get(UserService.class.getName());
        var meter = openTelemetry.getMeter(UserService.class.getName());
        this.operationCount = meter.counterBuilder("users.operation.count")
                .setDescription("Number of user operations")
                .setUnit("operations")
                .build();
        this.operationDuration = meter.histogramBuilder("users.operation.duration")
                .setDescription("Duration of user operations")
                .setUnit("s")
                .build();
    }

    /**
     * Create a new user.
     *
    * Creates a user and records a business-level span and operation telemetry.
     *
     * @param request request containing name and email
     * @return created user response
     */
    @Transactional
    public UserResponse createUser(UserRequest request) {
        return observeOperation("create", true, null, () -> {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new DuplicateEmailException("Email already exists: " + request.getEmail());
            }

            User user = new User();
            user.setName(request.getName());
            user.setEmail(request.getEmail());

            User saved = userRepository.save(user);
            return toResponse(saved);
        });
    }

    /**
     * Retrieve a user by id.
     *
    * The Java Agent creates the HTTP span; this method records metrics and logs
    * without creating an additional span.
     *
     * @param id user id
     * @return user response
     */
    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return observeOperation("get", false, id, () -> {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
            return toResponse(user);
        });
    }

    /**
     * Delete a user by id.
     *
     * This operation is intended to demonstrate coexistence of automatic and
     * manual instrumentation: framework-level tooling may produce the top-level HTTP span
     * while the candidate can add a business-level span around the delete operation.
     *
     * @param id user id
     */
    @Transactional
    public void deleteUser(Long id) {
        observeOperation("delete", true, id, () -> {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
            userRepository.delete(user);
            return null;
        });
    }

    private <T> T observeOperation(String operation, boolean createSpan, Long userId, Supplier<T> work) {
        Span span = createSpan
                ? tracer.spanBuilder(operation + "-user")
                        .setAttribute("operation.name", operation + "-user")
                        .startSpan()
                : Span.current();
        if (userId != null && createSpan) {
            span.setAttribute("user.id", userId);
        }

        long startNanos = System.nanoTime();
        String status = "error";
        try (Scope ignored = span.makeCurrent()) {
            logOperation(operation, "started", userId, null);
            try {
                T result = work.get();
                Long resultUserId = result instanceof UserResponse response ? response.getId() : userId;
                if (resultUserId != null && createSpan) {
                    span.setAttribute("user.id", resultUserId);
                }
                status = "success";
                if (createSpan) {
                    span.setStatus(StatusCode.OK);
                }
                logOperation(operation, status, resultUserId, null);
                return result;
            } catch (RuntimeException exception) {
                span.addEvent("exception", Attributes.of(
                    AttributeKey.stringKey("exception.type"), exception.getClass().getName(),
                    AttributeKey.stringKey("exception.message"), "User operation failed"));
                span.setStatus(StatusCode.ERROR);
                logOperation(operation, status, userId, exception);
                throw exception;
            }
        } finally {
            Attributes attributes = Attributes.of(OPERATION, operation, STATUS, status);
            operationCount.add(1, attributes);
            operationDuration.record((System.nanoTime() - startNanos) / 1_000_000_000.0, attributes);
            if (createSpan) {
                span.end();
            }
        }
    }

    private void logOperation(String operation, String status, Long userId, RuntimeException exception) {
        var spanContext = Span.current().getSpanContext();
        String traceId = spanContext.isValid() ? spanContext.getTraceId() : "none";
        String spanId = spanContext.isValid() ? spanContext.getSpanId() : "none";
        String userIdValue = userId == null ? "unknown" : userId.toString();

        if (exception == null) {
            logger.info("operation={} status={} user.id={} trace_id={} span_id={}",
                    operation, status, userIdValue, traceId, spanId);
        } else {
            logger.error("operation={} status={} user.id={} error.type={} trace_id={} span_id={}",
                    operation, status, userIdValue, exception.getClass().getSimpleName(), traceId, spanId);
        }

        var logRecord = telemetryLogger.logRecordBuilder()
                .setContext(Context.current())
                .setSeverity(exception == null ? Severity.INFO : Severity.ERROR)
                .setSeverityText(exception == null ? "INFO" : "ERROR")
                .setBody("User operation " + status)
                .setAttribute(OPERATION, operation)
                .setAttribute(STATUS, status)
                .setAttribute(AttributeKey.stringKey("user.id"), userIdValue)
                .setAttribute(AttributeKey.stringKey("trace_id"), traceId)
                .setAttribute(AttributeKey.stringKey("span_id"), spanId);
        if (exception != null) {
            logRecord.setAttribute(AttributeKey.stringKey("error.type"), exception.getClass().getSimpleName());
        }
        logRecord.emit();
    }

    /**
     * Map entity to response DTO.
     */
    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
