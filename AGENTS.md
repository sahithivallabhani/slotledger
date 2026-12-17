# SlotLedger Project Rules

All contributions in this repository must follow the engineering standards defined in [SKILL.md](.agents/skills/slotledger-engineering/SKILL.md).

## Non-Negotiable Guardrails
1. **Layered Architecture**: Keep strict `Controller -> Service -> Repository` boundaries. Controllers only accept/return DTO `record`s; Repositories hold persistence only; Services own business logic and `@Transactional` boundaries.
2. **DTO Validation**: Validate all incoming DTOs with Jakarta Bean Validation (`@Valid` / `@Validated`) and enforce domain invariants in services.
3. **Centralized Errors + Request IDs**: Route all exceptions through `GlobalExceptionHandler` returning `ApiErrorResponse` with `requestId` (propagated via `RequestIdFilter` / `X-Request-Id` / MDC). Never return raw stack traces or ad-hoc error payloads.
4. **Environment Variables Only**: Never hardcode passwords, tokens, or secrets in code, `application.yml`, or `docker-compose.yml`. Document every new env var in `.env.example`.
5. **Testing**: Write fast JUnit 5 unit/slice tests (`*Test`) for services and `@WebMvcTest` validation/error contracts, plus Testcontainers integration tests (`*IT`) against real PostgreSQL and Redis for persistence, migrations, and concurrency.
6. **Flyway Migrations**: Manage all schema changes via versioned SQL scripts in `backend/src/main/resources/db/migration/` with `ddl-auto: validate`.
