# SlotLedger Deployment Guide

## 1. Local Full-Stack Docker Compose

1. Copy the environment template and set local credentials:
   ```bash
   cp .env.example .env
   ```
   Ensure `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, and `JWT_SECRET` (at least 32 bytes) are set in `.env`.

2. Start all services (`postgres`, `redis`, `backend`, `frontend`):
   ```bash
   docker compose up --build -d
   docker compose ps
   ```

3. Access the application:
   - **Frontend**: `http://localhost:5173` (Nginx proxies `/api/*` to `backend:8080`)
   - **Backend Actuator Health**: `http://localhost:8080/actuator/health`

---

## 2. Required Environment Variables

| Variable | Required | Description |
| :--- | :--- | :--- |
| `POSTGRES_DB` | Yes | PostgreSQL database name |
| `POSTGRES_USER` | Yes | PostgreSQL username |
| `POSTGRES_PASSWORD` | Yes | PostgreSQL password |
| `REDIS_HOST` | Yes | Redis hostname |
| `REDIS_PORT` | Yes | Redis port (default `6379`) |
| `REDIS_PASSWORD` | Yes | Redis password |
| `JWT_SECRET` | Yes | HMAC-SHA256 signing secret (32+ bytes) |
| `JWT_EXPIRATION_SECONDS` | No | JWT TTL in seconds (default `3600`) |
| `CORS_ALLOWED_ORIGINS` | Yes | Comma-separated allowed frontend origins |
| `SPRING_PROFILES_ACTIVE` | No | Set `prod` in production (disables dev seed) |
| `VITE_API_BASE_URL` | Build-time | Frontend API base URL (`/api` when proxied) |

---

## 3. Free / Low-Cost Cloud Deployment Options

- **Render / Railway / Fly.io**:
  - Deploy `backend/Dockerfile` as a Web Service with managed PostgreSQL and Redis add-ons.
  - Deploy `frontend/Dockerfile` (or static `frontend/dist` on Vercel/Cloudflare Pages) with `VITE_API_BASE_URL` pointing to the backend URL and `CORS_ALLOWED_ORIGINS` set to the frontend URL.

---

## 4. Live Demo Smoke-Test Checklist

1. **Health Check**: `GET /actuator/health` returns `{"status":"UP"}`.
2. **Auth**: Register a new user via `POST /api/auth/register` or sign in with a seeded account (`admin@slotledger.local` / `SlotLedgerDev!123` in `local` profile).
3. **RBAC**: Confirm `USER` receives `403 FORBIDDEN` on `POST /api/resources`, while `ADMIN`/`MANAGER` succeeds (`201 Created`).
4. **Booking & Idempotency**: Book an available slot (`POST /api/bookings` with `Idempotency-Key`), retry with the same key (returns same booking), and confirm `bookedCount` increments.
5. **Waitlist & Auto-Promotion**: Fill a slot to capacity, join the waitlist (`POST /api/waitlist`), cancel the active booking (`DELETE /api/bookings/{id}`), and verify the waitlisted user is automatically promoted to `BOOKED`.
6. **Request IDs**: Confirm `X-Request-Id` is returned in response headers and in `ApiErrorResponse` bodies.
