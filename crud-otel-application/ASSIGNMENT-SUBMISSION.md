# OpenTelemetry Assignment Submission

## Practical Implementation

Implemented in the application source:

- `UserService` creates manual `create-user` and `delete-user` spans; GET uses only the Java Agent's automatic HTTP span.
- The Agent supplies automatic HTTP instrumentation and the global OpenTelemetry SDK.
- `users.operation.count` and the `users.operation.duration` histogram record create, get, and delete outcomes using `operation` and `status` attributes, without `user.id` metric cardinality.
- Application logs include operation, status, user ID when available, and trace/span IDs. Failure span events contain a sanitized exception type and message.

## Best Practices Review

```java
public void updateProfile(User user) {
	Span span = tracer.spanBuilder("update-profile").startSpan();
	span.setAttribute("user.password", user.getPassword()); // Do not record credentials in telemetry.
	database.save(user); // The span is not current, so child work cannot inherit its context.
} // The span is never ended; exceptions are not recorded or marked as errors.
```

The violations are:

1. The span is never ended. It should be ended in a `finally` block so success and failure both produce a complete span.
2. The span is not made current while `database.save(user)` runs, so nested work cannot inherit the intended parent context.
3. `user.password` is recorded as a span attribute. Passwords must never be included in telemetry.
4. Exceptions are neither recorded nor reflected with `StatusCode.ERROR`, so failed saves have no useful error information in the trace.

## Knowledge Check

1. **A) Logs, Metrics, Traces.** These are the three primary telemetry signals used to understand events, measurements, and request execution.
2. **B) OpenTracing and OpenCensus.** Their APIs and instrumentation efforts were unified under OpenTelemetry.
3. **C) The API defines interfaces for telemetry generation, while the SDK implements them and handles lifecycle.** Applications instrument against the API; the SDK configures processing and export.
4. **C) It allows telemetry collection without modifying application source code.** The Java Agent instruments supported frameworks at runtime.
5. **B) To standardize naming rules for attributes, span names, and metrics.** Shared conventions make telemetry consistent across libraries and services.
6. **B) `traceparent`.** W3C Trace Context uses this header to propagate trace and parent-span identifiers.
7. **B) It provides a vendor-neutral centralized pipeline for processing and exporting telemetry.** A Collector can receive, process, and route telemetry without coupling the application to a backend.
8. **A) Head Sampling happens at the start of a trace, Tail Sampling happens after the trace completes.** Tail sampling can use completed trace details when deciding what to retain.
9. **B) A set of user-defined key-value pairs that propagate across services.** Baggage carries contextual values; it is not a storage mechanism for logs.
10. **C) OTLP.** OpenTelemetry Protocol is the native, vendor-neutral protocol for exporting telemetry.

## Troubleshooting Analysis: Failed Delete

Request: `DELETE /users/999` returned HTTP 404.

1. **Which operation failed?** The `delete` operation for user ID `999`.
2. **Where did it fail?** `UserService.deleteUser` could not find ID `999` and threw `UserNotFoundException`; `GlobalExceptionHandler` returned HTTP 404.
3. **How is the error represented in the trace?** The automatic HTTP DELETE span has a manual `delete-user` child marked `ERROR`, with an exception event. Both spans belong to trace `ce7170982b97dbfad7053824df769e71`.
4. **Which log belongs to the trace?** The error log has `operation=delete`, `status=error`, `user.id=999`, `error.type=UserNotFoundException`, `trace_id=ce7170982b97dbfad7053824df769e71`, and `span_id=2305c3537d91f278`, matching the failed delete span.
5. **How is the failure reflected in metrics?** `users.operation.count` records the failed attempt with `operation=delete,status=error`; `users.operation.duration` records its duration with the same attributes.

## Evidence To Submit

Attach the three screenshots captured in the instructor Grafana environment:

- Trace: failed DELETE with the automatic HTTP span and `delete-user` child.
- Metrics: `users.operation.count` with operation/status labels and `users.operation.duration` histogram buckets.
- Logs: failed DELETE record with operation, status, user ID, and matching trace/span IDs.