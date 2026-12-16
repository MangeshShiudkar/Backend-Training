# User CRUD with OpenTelemetry

## Prerequisites

- JDK 17 or newer
- Maven
- The instructor-provided OTLP endpoint and authorization header for the observability backend

## Build and Run Without Telemetry

From this directory:

```sh
mvn clean package
mvn spring-boot:run
```

The API listens on `http://localhost:8080`.

## Run With the OpenTelemetry Java Agent

Download the Java Agent into this directory and build the application:

```sh
curl -L -o opentelemetry-javaagent.jar https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar
mvn clean package
```

Set the endpoint and credentials supplied by the instructor. Do not commit credentials:

```sh
export OTEL_SERVICE_NAME=crud-otel-application
export OTEL_EXPORTER_OTLP_ENDPOINT="<instructor OTLP endpoint>"
export OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf
export OTEL_EXPORTER_OTLP_HEADERS="Authorization=Basic <instructor-provided value>"
export OTEL_TRACES_EXPORTER=otlp
export OTEL_METRICS_EXPORTER=otlp
export OTEL_LOGS_EXPORTER=otlp
export OTEL_INSTRUMENTATION_JDBC_ENABLED=false
```

For a local Collector, use its OTLP/HTTP endpoint, commonly `http://localhost:4318`. Grafana Cloud endpoints and authorization values are account- and region-specific; use the complete values from the instructor setup.

Start the application with the Agent:

```sh
java -javaagent:./opentelemetry-javaagent.jar -jar target/observability-skeleton-0.0.1-SNAPSHOT.jar
```

The Agent supplies the global SDK, OTLP exporters, context propagation, and automatic HTTP server spans. The application uses the OpenTelemetry API for service instrumentation; it does not initialize a second SDK.

## Generate API Traffic

The in-memory database is seeded with users 1, 2, and 3 at startup. Run these requests while the application is running:

```sh
curl -i -X POST http://localhost:8080/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Alice","email":"alice@example.com"}'
curl -i http://localhost:8080/users/1
curl -i http://localhost:8080/users/999
curl -i -X DELETE http://localhost:8080/users/2
curl -i -X DELETE http://localhost:8080/users/999
```

The missing-user requests return HTTP 404. A repeated POST with the same email returns HTTP 409.

## Instrumentation

- The Java Agent creates the HTTP/server span. GET has no additional manual span; DELETE has a `delete-user` child span. CREATE has a `create-user` span.
- The service records `users.operation.count` and the `users.operation.duration` histogram for `create`, `get`, and `delete`, with only `operation` and `status` metric attributes.
- Console logs and structured OpenTelemetry log records include operation, status, user ID when known, and the active trace and span IDs. Passwords and other sensitive values are not logged.
- Failed operations record the exception and set the active span status to `ERROR`.


