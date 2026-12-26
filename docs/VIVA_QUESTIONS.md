# AutoCare360 — Viva Questions & Answers (32 Questions)

### Architecture & Spring Boot
1. **Why a modular monolith instead of microservices?** Keeps ACID database transactions simple across booking, inventory, and billing while preserving clean layer separation (`controller -> service -> repository`).
2. **Why use DTOs instead of returning JPA entities?** Prevents leaking internal fields (like `passwordHash`), avoids lazy-loading serialization loops, and decouples API contracts from DB schema.
3. **What is `@RestControllerAdvice`?** A centralized exception handler converting domain/validation errors into consistent `ApiResponse` JSON envelopes with proper HTTP status codes.
4. **Why set `spring.jpa.hibernate.ddl-auto=validate`?** Ensures Flyway remains the single source of truth for schema changes and prevents accidental destructive alterations.
5. **What is Flyway?** A database migration tool applying versioned SQL scripts (`V1__init_schema.sql`) deterministically on startup.
6. **What does `@Transactional` guarantee?** Atomicity — if any step (e.g. stock deduction or ledger write) fails, all DB changes in that transaction roll back together.
7. **Why use Java 21 records for DTOs?** Concise, immutable data carriers with automatic constructors, getters, `equals`, `hashCode`, and `toString`.
8. **What is Spring Boot Actuator used for?** Exposes operational endpoints like `/actuator/health` for Docker health checks and monitoring.

### Security & Authentication
9. **How are passwords stored?** Using `BCryptPasswordEncoder(12)`, which applies per-user random salts and adaptive hashing cost.
10. **Why store the JWT access token in memory instead of `localStorage`?** Protects it from being stolen by injected JavaScript (XSS). Session persistence across page reloads uses an `HttpOnly` refresh cookie.
11. **What is refresh-token rotation?** Every `/auth/refresh` call revokes the old refresh token and issues a new one; replaying a revoked token triggers reuse detection and revokes all sessions for that user.
12. **How is CSRF handled?** Cookie-authenticated endpoints (`/refresh`, `/logout`) enforce double-submit validation comparing `XSRF-TOKEN` cookie with `X-XSRF-TOKEN` header.
13. **Why are role checks required on the backend if the frontend hides menus?** Frontend checks are only UX; attackers can call APIs directly with `curl` or Postman.
14. **How do you prevent IDOR (Insecure Direct Object Reference)?** Every service checks ownership (e.g. `vehicle.getOwner().getId().equals(currentUser.getId())`) and throws `403 Forbidden` otherwise.
15. **How does login rate limiting work?** An in-memory sliding-window limiter tracks failed attempts per `ip|email` and returns `429 Too Many Requests` when exceeded.
16. **Why does the QR code contain only `AUTOCARE360:SR-...`?** Embedding names, emails, or tokens in a printed workshop QR would leak PII and create an authorization bypass risk.

### Database & Concurrency
17. **How do you prevent double-booking of the same time slot?** `AppointmentSlotRepository.findForUpdate()` acquires a `PESSIMISTIC_WRITE` row lock inside `@Transactional` before incrementing `booked_count`.
18. **How do you prevent negative inventory under concurrent requests?** `@Version` optimistic locking on `spare_parts` plus unreserved-stock validation and transactional `inventory_transactions` ledger entries.
19. **Why use `BigDecimal` instead of `double` for billing?** Binary floating-point types (`double`/`float`) introduce rounding errors (e.g. `0.1 + 0.2 != 0.3`). `BigDecimal` with `RoundingMode.HALF_UP` guarantees exact financial arithmetic.
20. **How do historical invoices stay accurate if part prices change later?** `parts_usage` stores `unit_price_snapshot` and `tax_rate_snapshot` at the moment of consumption.
21. **How do you prevent duplicate inventory deductions on retries?** Clients send an `idempotencyKey` with a `UNIQUE` DB constraint; repeated calls return the existing usage record without deducting again.
22. **Why archive vehicles instead of deleting them?** Vehicles linked to appointments or service requests must be preserved so digital service history and tax invoices remain intact.

### Real-Time & Scheduler
23. **How does real-time service tracking work?** Spring WebSocket with STOMP over SockJS pushes status events from `RealtimeEventPublisher` inside a `TransactionSynchronization.afterCommit()` callback.
24. **Why publish WebSocket events in `afterCommit()`?** So clients never receive notifications for a database update that later rolls back.
25. **How are WebSocket subscriptions secured?** `WebSocketAuthInterceptor` validates the JWT on `CONNECT` and authorizes every `SUBSCRIBE` topic against role and service-request ownership.
26. **What if WebSocket disconnects?** STOMP.js auto-reconnects every 5 seconds, and TanStack Query polls/refetches via REST fallback.
27. **How are maintenance reminders automated?** `@Scheduled(cron = "0 0 8 * * *")` runs `ReminderService.processScheduledReminders()`, updating statuses and setting `notified_*` flags to avoid duplicates.

### Frontend & DevOps
28. **Why use TanStack Query instead of raw `useEffect` fetching?** Provides automatic caching, request deduplication, loading/error states, and easy invalidation after mutations or WebSocket events.
29. **How does Axios handle expired JWTs seamlessly?** A response interceptor catches `401`, calls `/auth/refresh` once via a shared promise queue, updates the in-memory token, and retries the original request transparently.
30. **Why use React Hook Form + Zod?** Uncontrolled form performance with strongly typed, declarative client-side schema validation matching backend rules.
31. **What does Nginx do in Docker Compose?** Serves the built React static bundle, provides SPA fallback routing (`try_files`), and reverse-proxies `/api/` and `/ws/` to the backend container.
32. **What happens in the GitHub Actions CI pipeline?** Checks out code, runs Maven `verify`, runs frontend lint, TypeScript check, Vitest unit tests, production Vite build, and validates both Docker image builds.
