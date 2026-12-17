---
name: slotledger-engineering
description: >-
  Project engineering rules and architectural standards for SlotLedger.
  Use when designing, implementing, reviewing, or testing any backend (Java 21 + Spring Boot)
  or frontend (React + TypeScript + Vite) feature, endpoint, data model, or config in SlotLedger.
---

# SlotLedger Engineering Rules & Architecture Standards

SlotLedger is a resource reservation, waitlist, and fairness-queue system built with **Java 21 + Spring Boot** (backend), **React + TypeScript + Vite** (frontend), **PostgreSQL**, and **Redis**. Every change must adhere to the standards below.

---

## 1. Clean Layered Architecture (`Controller -> Service -> Repository`)

Strict downward dependency flow is mandatory on the backend:

```text
HTTP Request
   │
   ▼
Controller   (@RestController)   ── HTTP mapping, DTO validation, response status
   │
   ▼
Service      (@Service)          ── Business logic, transactions (@Transactional), fairness/queue rules, Redis coordination
   │
   ▼
Repository   (Spring Data JPA)   ── Persistence queries only; no business rules
   │
   ▼
PostgreSQL / Redis
```

### Rules
- **Controllers**:
  - Accept and return **DTOs** (`record` classes) only—never expose JPA `@Entity` classes directly in request or response payloads.
  - Contain zero business logic, zero direct `Repository` injection, and zero direct `EntityManager` or `RedisTemplate` usage.
  - Delegate all work to a `@Service` interface/class.
- **Services**:
  - Own domain invariants, state transitions, idempotency, locking/fairness-queue policies, and `@Transactional` boundaries.
  - May coordinate across repositories and Redis abstractions, and map between Entities and DTOs.
  - Throw explicit domain/application exceptions (never `ResponseStatusException` leaked from deep services without structured error codes, and never swallow exceptions silently).
- **Repositories**:
  - Extend Spring Data interfaces (`JpaRepository`, etc.) or encapsulate Redis data-access adapters.
  - Contain no HTTP concepts, no DTO mapping, and no cross-aggregate business orchestration.
- **Frontend Layering**:
  - Keep HTTP calls isolated in `src/api/` using the shared typed client (`ApiErrorResponse` handling and `X-Request-Id` extraction).
  - Keep domain/feature components and hooks inside `src/features/<feature>/`, separate from reusable UI primitives in `src/components/`.

---

## 2. DTO Validation

- **Backend**:
  - Use immutable **Java 21 `record`s** for request and response DTOs.
  - Annotate all incoming request DTOs with Jakarta Bean Validation constraints (`@NotNull`, `@NotBlank`, `@Positive`, `@Future`, `@Size`, etc.) and trigger validation with `@Valid` on `@RequestBody` and `@Validated` on `@RequestParam` / `@PathVariable` controllers.
  - Perform cross-field and temporal invariants (e.g., `endTime` strictly after `startTime`) via custom Bean Validation annotations or explicit service-level validation returning a structured `400` / `422` error.
- **Frontend**:
  - Define strict TypeScript interfaces/types matching backend DTO contracts in `src/types/`.
  - Validate user inputs on the client before submission while always treating server-side validation as authoritative.

---

## 3. Centralized Error Responses with Request IDs

All HTTP errors must flow through `GlobalExceptionHandler` (`@RestControllerAdvice`) and return a single consistent JSON envelope (`ApiErrorResponse`):

```json
{
  "timestamp": "2026-12-15T05:12:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/reservations",
  "requestId": "8f3c2a1e-4b2d-4c9a-9e12-1a2b3c4d5e6f",
  "fieldErrors": [
    { "field": "startTime", "message": "must be in the future" }
  ]
}
```

### Rules
- **Request ID Propagation**:
  - `RequestIdFilter` reads an incoming `X-Request-Id` header if valid, or generates a UUIDv4.
  - The request ID is bound to SLF4J `MDC` (`requestId`), attached to the HTTP response `X-Request-Id` header, and included in every `ApiErrorResponse`.
- **No Raw Stack Traces or Internal Leaks**:
  - Never expose stack traces, SQL errors, or internal class names in API responses.
  - Log full exception details server-side at `ERROR` (5xx) or `WARN` (4xx) with the `requestId` in MDC; return safe, actionable messages and stable machine-readable `code` strings to clients.
- **No Ad-Hoc Error Shapes**:
  - Controllers must not catch exceptions to build custom `Map<String, Object>` or `String` error bodies.

---

## 4. Environment Variable Configuration (No Hardcoded Secrets)

- **Zero Hardcoded Secrets**:
  - Never commit passwords, API keys, JWT signing secrets, database credentials, or Redis passwords in `application.yml`, `docker-compose.yml`, source files, or tests.
- **Configuration Rules**:
  - All environment-specific and sensitive values in `application.yml` must use Spring property placeholders backed by environment variables (e.g., `${POSTGRES_PASSWORD}`, `${REDIS_PASSWORD}`).
  - Local development defaults in `application.yml` are permitted only for non-sensitive structural settings (e.g., `SERVER_PORT:8080`, `POSTGRES_HOST:localhost`). Secrets must require explicit env injection (or dedicated `application-test.yml` / Testcontainers ephemeral values).
  - Any new environment variable added to `application.yml`, `docker-compose.yml`, or `frontend` (`VITE_*`) **must** be documented in `.env.example` with safe placeholder values.
  - Never expose server secrets in `VITE_*` frontend variables (Vite embeds `VITE_*` values into the public client bundle).

---

## 5. Unit & Integration Testing Rules

- **Test Pyramid & Naming**:
  - **Unit Tests (`*Test.java`)**:
    - Test services, fairness-queue algorithms, domain state transitions, and `@WebMvcTest` controller validation/error serialization in isolation using JUnit 5, Mockito, and AssertJ.
    - Must run fast without Docker or external services.
  - **Integration Tests (`*IT.java` or `@SpringBootTest`)**:
    - Verify repository queries, Flyway migrations, Redis operations, and end-to-end HTTP flows against real **PostgreSQL** and **Redis** via **Testcontainers** (never H2 in-memory substitution for Postgres-specific locking/queries).
- **Mandatory Coverage for New Features**:
  - Every new service method requires unit tests covering happy paths, boundary conditions, and conflict/fairness edge cases.
  - Every new controller endpoint requires validation and centralized error-response tests (`@WebMvcTest`) verifying `status`, `code`, `fieldErrors`, and `requestId` header/body presence.
  - Concurrency-sensitive reservation, waitlist promotion, and fairness-queue changes require integration tests proving correctness under concurrent access.
- **Frontend Tests**:
  - Test API error parsing, request-ID handling, and key state transitions with Vitest / React Testing Library as features are added.

---

## 6. Database & Migration Discipline

- Schema changes must be authored as forward-only, versioned **Flyway** migrations in `backend/src/main/resources/db/migration/` (`V{N}__{description}.sql`).
- JPA must run with `spring.jpa.hibernate.ddl-auto=validate`—never `update` or `create-drop` outside isolated throwaway experiments.
