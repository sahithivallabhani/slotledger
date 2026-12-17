# SlotLedger

**SlotLedger** is a resource reservation, waitlist, and fairness-queue system built with **Java 21 + Spring Boot**, **React + TypeScript + Vite**, **PostgreSQL**, and **Redis**.

> **Status:** Initial repository skeleton, infrastructure configuration, and project engineering rules. Business endpoints and domain tables are intentionally deferred for review.

---

## Architecture Overview

```mermaid
flowchart LR
    Client["Web Browser / API Client"]
    Frontend["React + TypeScript + Vite<br/>(frontend/)"]

    subgraph Backend["Spring Boot 3 (Java 21) — backend/"]
        Filter["RequestIdFilter<br/>(X-Request-Id + MDC)"]
        Controller["Controllers<br/>(DTO Validation)"]
        Advice["GlobalExceptionHandler<br/>(ApiErrorResponse)"]
        Service["Services<br/>(Transactions & Fairness Rules)"]
        Repo["Repositories / Redis Adapters"]
    end

    PG[("PostgreSQL 16<br/>(Flyway + JPA)")]
    Redis[("Redis 7<br/>(Queues / Locks / Ephemeral State)")]

    Client --> Frontend
    Frontend -->|REST JSON + X-Request-Id| Filter
    Client -->|REST JSON + X-Request-Id| Filter
    Filter --> Controller
    Controller --> Service
    Controller -.->|Exceptions| Advice
    Service -.->|Domain Errors| Advice
    Service --> Repo
    Repo --> PG
    Repo --> Redis
```

---

## Repository Structure

```text
slotledger/
├── .agents/
│   └── skills/
│       └── slotledger-engineering/
│           └── SKILL.md            # Engineering rules & architecture skill
├── AGENTS.md                       # Always-active workspace engineering rules
├── docker-compose.yml              # Local PostgreSQL 16 + Redis 7 services
├── .env.example                    # Required environment variable template
├── README.md
├── backend/                        # Java 21 + Spring Boot (Maven)
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/slotledger/
│       │   │   ├── SlotLedgerApplication.java
│       │   │   ├── common/
│       │   │   │   ├── error/      # ApiErrorResponse, FieldErrorDetail, GlobalExceptionHandler
│       │   │   │   └── web/        # RequestIdFilter (X-Request-Id + MDC)
│       │   │   ├── config/         # CorsConfig & infrastructure configuration
│       │   │   ├── resource/       # Resource domain package (controller/service/repository/domain/dto)
│       │   │   ├── reservation/    # Reservation domain package
│       │   │   ├── waitlist/       # Waitlist domain package
│       │   │   └── fairness/       # Fairness-queue domain package
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/
│       │           └── V1__init_schema.sql
│       └── test/
│           ├── java/com/slotledger/
│           └── resources/
│               └── application-test.yml
└── frontend/                       # React + TypeScript + Vite
    ├── package.json
    ├── index.html
    ├── vite.config.ts
    └── src/
        ├── api/                    # Typed HTTP client with X-Request-Id & ApiErrorResponse parsing
        ├── components/             # Shared UI components
        ├── features/               # Domain feature modules
        ├── hooks/                  # Shared React hooks
        └── types/                  # Shared TypeScript API contracts
```

---

## Prerequisites

- **Docker & Docker Compose** (for PostgreSQL 16 and Redis 7)
- **Java 21 (JDK 21)** & **Maven 3.9+** (for backend)
- **Node.js 22+** & **npm 10+** (for frontend)

---

## Local Setup

### 1. Configure Environment Variables

```bash
cp .env.example .env
# Edit .env with local credentials before starting services
```

### 2. Start Full Stack with Docker Compose

```bash
docker compose up --build -d
docker compose ps
```

- **Frontend**: `http://localhost:5173`
- **Backend Health**: `http://localhost:8080/actuator/health`

For cloud deployment options, environment variables, and a live demo smoke-test checklist, see [docs/deployment.md](./docs/deployment.md).

### 3. Run the Backend (Spring Boot)

```bash
cd backend
mvn spring-boot:run
```

The backend exposes Actuator health at `http://localhost:8080/actuator/health`.

### 4. Run the Frontend (React + Vite)

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server runs at `http://localhost:5173`.

---

## Engineering Standards

All development standards—including `Controller -> Service -> Repository` layering, DTO validation, centralized `ApiErrorResponse` error handling with `X-Request-Id`, environment-variable-only secret management, and unit/integration testing rules—are documented in:

- [AGENTS.md](./AGENTS.md)
- [.agents/skills/slotledger-engineering/SKILL.md](./.agents/skills/slotledger-engineering/SKILL.md)
