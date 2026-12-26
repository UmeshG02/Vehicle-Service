# AutoCare360 — System Architecture

## 1. Architectural Style
AutoCare360 uses a **modular monolithic architecture** with clear separation of concerns. This keeps deployment, local development, transactional integrity, and debugging straightforward for a production-style academic platform without unnecessary microservice overhead.

```mermaid
flowchart TB
    subgraph Client["Client Tier (Browser)"]
        UI["React 18 + TypeScript + Tailwind SPA"]
        TQ["TanStack Query Cache"]
        STOMP["STOMP.js WebSocket Client"]
    end

    subgraph Proxy["Edge / Reverse Proxy"]
        NGINX["Nginx (Docker prod) / Vite Proxy (dev)"]
    end

    subgraph Backend["Application Tier (Spring Boot 3 / Java 21)"]
        SEC["Spring Security + JWT Filter + CSRF + Rate Limiter"]
        CTRL["REST Controllers (/api/v1/*) & STOMP Handlers"]
        SVC["Transactional Service Layer + State Validator"]
        SCHED["Spring Scheduler (Maintenance Reminders)"]
        WS["SimpMessagingTemplate (WebSocket Broker)"]
        PDF["OpenPDF + ZXing Generators"]
        REPO["Spring Data JPA Repositories"]
    end

    subgraph Data["Persistence Tier"]
        MYSQL["MySQL 8 (Flyway Migrations, InnoDB, ACID)"]
    end

    UI --> TQ --> NGINX
    UI --> STOMP --> NGINX
    NGINX -->|/api/v1/*| SEC
    NGINX -->|/ws/*| WS
    SEC --> CTRL --> SVC
    SVC --> REPO --> MYSQL
    SVC --> WS
    SVC --> PDF
    SCHED --> SVC
```

## 2. Backend Layer Responsibilities
- `config/`: Security, CORS, WebSocket, OpenAPI/Swagger, Async/Scheduling, Jackson & Timezone configuration.
- `security/`: JWT token provider, authentication filter, rate limiter, custom user details service, CSRF helper, authorization helpers.
- `controller/`: Thin REST controllers handling HTTP routing, validation (`@Valid`), role annotations (`@PreAuthorize`), and wrapping results in `ApiResponse<T>`.
- `service/`: Core business logic, `@Transactional` boundaries, ownership checks, state-transition validation (`ServiceStatusTransitionValidator`), optimistic locking retries, PDF/QR generation, audit logging, notification dispatch.
- `repository/`: Spring Data JPA interfaces with parameterized JPQL queries, `@Lock` pessimistic/optimistic concurrency controls where needed, and `JpaSpecificationExecutor` for dynamic filtering.
- `entity/`: Normalized JPA entities mapped to MySQL tables with Hibernate `ddl-auto=validate`.
- `dto/`: Java 21 `record` types for request/response payloads (JPA entities are never exposed directly).
- `enums/`: Strongly typed domain enums (`Role`, `AppointmentStatus`, `ServiceRequestStatus`, `EstimateStatus`, `PaymentStatus`, `PaymentMethod`, `InventoryTransactionType`, `ReminderStatus`, `VehicleType`, `FuelType`, `TransmissionType`, `MechanicSpecialization`, `ServicePriority`).
- `exception/`: Domain exceptions + `@RestControllerAdvice` global exception handler.
- `scheduler/`: Scheduled jobs for maintenance reminder generation, status updates (UPCOMING → DUE → OVERDUE), and notification dispatch.
- `websocket/`: Authenticated STOMP handshake/channel interceptors, subscription authorization, and live event publisher.

## 3. Frontend Layer Responsibilities
- `src/api/`: Axios instance with in-memory access token injection, automatic refresh-token retry queue, CSRF token header forwarding, and domain API modules.
- `src/context/`: AuthContext (in-memory JWT, silent session restore via HttpOnly cookie, role helpers) and Notification/WebSocket context.
- `src/routes/`: Protected route guards enforcing role-based access and redirecting unauthenticated users cleanly.
- `src/layouts/`: PublicLayout and responsive DashboardLayout (collapsible sidebar, topbar, breadcrumbs, notification bell, profile menu).
- `src/components/`: Reusable UI primitives (Card, Badge, StatusPill, Modal, ConfirmDialog, DataTable, Skeleton, EmptyState, Pagination, StatCard, ServiceTimeline, QrCodeModal).
- `src/pages/`: Role-scoped feature pages under `public/`, `auth/`, `customer/`, `advisor/`, `mechanic/`, and `admin/`.

## 4. Technical Risks & Mitigations
| Risk | Mitigation |
|------|------------|
| Concurrent double-booking of same slot | Unique slot row locked with `@Lock(PESSIMISTIC_WRITE)` inside `@Transactional` booking method + active-vehicle check. |
| Inventory overselling under concurrent jobs | `@Version` optimistic locking on `spare_parts` + DB non-negative check constraints + transactional stock ledger (`inventory_transactions`). |
| Floating-point billing drift | `BigDecimal` with `RoundingMode.HALF_UP` across Java backend and `DECIMAL(12,2)` in MySQL. |
| Duplicate payment / invoice / reminder | Unique DB constraints (`invoices.service_request_id`, `payments.idempotency_key`, `feedback.service_request_id`, reminder composite key) + service checks. |
| Unauthorized WebSocket eavesdropping | JWT validated on STOMP `CONNECT`; `SUBSCRIBE` interceptor verifies caller role and ownership of the requested service request or user queue. |
| Refresh-token theft / CSRF | Access token kept in JS memory only; refresh token stored hashed (SHA-256) in DB and delivered as `HttpOnly`, `SameSite=Lax` cookie with double-submit CSRF token check. |
| Environment port / MySQL availability | Docker Compose includes MySQL 8 with healthcheck; manual dev supports local MySQL 8; automated tests run cleanly on H2 MySQL-mode when Docker/MySQL are absent. |
