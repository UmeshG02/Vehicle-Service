# AutoCare360 — Actual Test Results

Execution Date: 2026-12-26

## Backend (Maven / JUnit 5 / Mockito / MockMvc)
Command: `mvn.cmd -f backend/pom.xml -B package`
- **Build Artifact**: `backend/target/autocare360-backend-1.0.0.jar` — **BUILD SUCCESS**
- **Tests run**: **7**, Failures: **0**, Errors: **0**, Skipped: **0**
  - `AutoCare360IntegrationTest`: 1/1 passed (21-step MockMvc lifecycle: auth, RBAC 401/403, registration normalization, duplicate vehicle 409, cross-customer 403 ownership check, past-date rejection, booking, advisor confirm/check-in, SR & job card QR, invalid status jump, estimate & approval, mechanic assignment, idempotent inventory deduction, insufficient stock 409, mandatory task guard, invoice calculation & duplicate 409, OpenPDF A4 PDF bytes, partial payment delivery block, settlement + delivery + auto reminder, single feedback 409, real admin revenue `3658.00`)
  - `SecurityAndBillingUnitTests`: 4/4 passed (`MoneyUtil` BigDecimal & reg normalization, `LoginRateLimiter` brute-force blocking & reset, `JwtService` signing/tamper rejection/refresh hashing, `WebSocketAuthInterceptor` unauthenticated `CONNECT` & unauthorized cross-customer/staff `SUBSCRIBE` rejection)
  - `ServiceStatusTransitionValidatorTest`: 2/2 passed (valid transitions & delivered/cancelled immutability)

## Frontend (TypeScript / ESLint / Vitest / Vite)
Commands executed in `frontend/`:
- `npm run typecheck`: **PASS** (0 errors)
- `npm run lint`: **PASS** (0 errors; 3 advisory `react-refresh` warnings)
- `npm run test` (Vitest): **PASS — 2/2 files, 4/4 tests passed** (`App.test.tsx`, `components.test.tsx`)
- `npm run build` (`tsc -b && vite build`): **PASS** — 2222 modules transformed (`dist/assets/index-6OLFw5Aq.js`, `dist/assets/index-DOBAtopL.css`)

## Live Runtime Verification
- Backend `http://localhost:8080/actuator/health`: `{"status":"UP"}`
- Frontend `http://localhost:5173`: HTTP `200`
- 13-step live API lifecycle against running server: **PASS** (auth, refresh rotation + CSRF, booking, estimate revision re-approval, mechanic recommendation, idempotent inventory deduction, OpenPDF A4 PDF, partial/full payment, delivery + auto reminder, history, feedback, admin revenue `13496.42`, CSV export)
- Vite proxy `/api/v1/*` sweep (23 Admin/Customer/Mechanic endpoints): **PASS** (`success=true`)
- SockJS/STOMP `/ws/info`: HTTP `200` (`websocket: true`); live STOMP session `CONNECT(1)-CONNECTED(1)`

## Infrastructure Verification Notes
- **Docker Compose YAML**: `docker compose config --quiet` passed (exit code `0`).
- **Docker Desktop Daemon**: Not running during verification, so live container build/start (`docker compose up --build`) was not executed.
- **Local MySQL 8**: Port `3306` reachable; live preview used the persistent local H2 file-based profile (`local`) because default `root` credentials returned `ERROR 1045`. Set `DB_USERNAME`/`DB_PASSWORD` with the default `dev` profile for real MySQL 8 + Flyway.
- **Browser Automation**: Chrome remote debugging (`DevToolsActivePort`) was not enabled on this host; please perform a quick manual UI walkthrough at `http://localhost:5173`.
