# effort-tracker-api

Backend for the Effort Tracking Application. Java 21, Spring Boot 4, Maven,
PostgreSQL, Flyway for migrations.

## Prerequisites

- JDK 21 (Temurin)
- Docker Desktop (for local PostgreSQL)

## Running locally

1. Start Postgres:
   ```powershell
   docker compose up -d
   ```
2. Copy `.env.example` to `.env` and adjust if needed, then export those
   variables into your shell (or set them in your IDE's run configuration).
   Defaults in `.env.example` already match the `docker-compose.yml` service,
   so for local dev you can usually skip this step.
3. Run the app:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. API docs / test endpoints: http://localhost:8080/swagger-ui.html

## Tests

```powershell
.\mvnw.cmd test
```

Tests run against a real, throwaway PostgreSQL container via Testcontainers
(requires Docker running) — no mocking the database.
