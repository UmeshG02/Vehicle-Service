# AutoCare360 — Actual Test Results

Execution Date: 2026-12-26

## Backend (Maven / JUnit 5 / MockMvc)
Command: `mvn.cmd -f backend/pom.xml -B test`
- **Compilation**: 126 main source files + 2 test files compiled on Java 21 — **BUILD SUCCESS**
- **Tests run**: **3**, Failures: **0**, Errors: **0**, Skipped: **0**
  - `ServiceStatusTransitionValidatorTest`: 2/2 passed (valid workflow transitions + rejection of invalid transitions & delivered modifications)
  - `AutoCare360IntegrationTest`: 1/1 passed — full 21-step end-to-end MockMvc scenario covering registration, login, 401/403 RBAC, registration normalization, duplicate vehicle 409, cross-customer 403 ownership check, past-date rejection, booking, advisor confirm/check-in, SR & job card QR code generation, invalid status jump rejection, estimate calculation & approval, mechanic assignment, work start, idempotent spare part deduction, insufficient inventory 409, mandatory task guard, invoice generation & duplicate 409, OpenPDF A4 PDF download, partial payment delivery block, full settlement & delivery with auto reminder, single feedback enforcement, and real admin analytics revenue (`3658.00`).

## Frontend (TypeScript / ESLint / Vitest / Vite)
Commands executed in `frontend/`:
- `npm run typecheck`: **PASS** (0 errors)
- `npm run lint`: **PASS** (0 errors; 3 remaining `react-refresh` advisory warnings)
- `npm run test` (Vitest): **PASS** — 1/1 test file, 1/1 test passed (`src/test/App.test.tsx`)
- `npm run build` (`tsc -b && vite build`): **PASS** — 2222 modules transformed, built in 8.73s (`dist/assets/index-CpbtoU_Q.js`, `dist/assets/index-xOsgv41G.css`)

## Live Runtime End-to-End Verification (2026-12-26)
Verified against live backend (`http://localhost:8080`, `local` H2 file-backed profile) and live Vite proxy (`http://localhost:5173`):
- **13-step full API lifecycle**: **PASS** (health `UP`, all 4 role logins, wrong-role rejection, refresh-token rotation + CSRF double-submit, fresh customer registration, normalized vehicle registration, booking, confirm + check-in + SR creation, revised higher estimate re-approval check, recommended mechanic assignment, idempotent inventory deduction `35 -> 34`, invoice `2230.20` + A4 PDF `2562` bytes, partial + full payment, delivery + auto reminder, service history, feedback, admin revenue `13496.42`, and CSV export `457` bytes).
- **Proxied endpoint sweep**: All 23 Admin, Customer, and Mechanic REST endpoints via `http://localhost:5173/api/v1/*` returned `success=true`; SockJS/WebSocket `/ws/info` returned HTTP `200` (`websocket: true`), and a live STOMP session connected successfully (`CONNECT(1)-CONNECTED(1)`).
- **Live Browser Automation**: Could not start Chrome DevTools session because Chrome remote debugging (`DevToolsActivePort`) is not enabled on this host.

## Infrastructure & External Verification
- **Local MySQL 8**: Port `3306` reachable (`True`). Note: Hibernate `ddl-auto=validate` against live MySQL + Flyway `V1__init_schema.sql` requires local DB credentials (`DB_USERNAME`/`DB_PASSWORD`) and was not run destructively against existing local MySQL databases.
- **Docker Compose**: `docker-compose.yml`, `backend/Dockerfile`, `frontend/Dockerfile`, and `frontend/nginx.conf` are complete. Live container build/start could not be run because Docker Desktop daemon (`dockerDesktopLinuxEngine`) was not running during verification.
