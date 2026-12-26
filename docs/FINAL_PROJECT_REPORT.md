# AutoCare360 — Final Academic Project Report

## 1. Executive Summary
**AutoCare360** is a full-stack Vehicle Service and Maintenance Management System designed as a modular monolith using **React 18 + TypeScript + Tailwind CSS** on the frontend, **Java 21 + Spring Boot 3.3.5 + Spring Security + JPA** on the backend, and **MySQL 8** managed by **Flyway**.

## 2. Core Modules Implemented
1. **Authentication & RBAC** (4 roles, JWT in memory, HttpOnly rotating refresh cookie, CSRF double-submit, login rate limiting)
2. **Vehicle Management** (registration normalization, uniqueness, odometer check, archival preserving history)
3. **Service Categories & Pricing** (13 seeded categories, admin CRUD)
4. **Appointment Booking** (5-step wizard, operating hours, `PESSIMISTIC_WRITE` slot locking, reschedule/cancel)
5. **Service Advisor Operations** (confirm/reject/check-in, SR creation, digital job cards with PII-free QR codes, QC inspection)
6. **Estimates & Revision Approvals** (multi-line tax/discount calculation, re-approval on price increase)
7. **Mechanic Workspace** (recommended assignment by specialization & load, mandatory checklist guard, parts consumption)
8. **Spare Parts Inventory** (SKU uniqueness, optimistic locking, idempotent deduction, movement ledger, low-stock alerts)
9. **Real-Time Tracking** (authenticated STOMP WebSocket + SockJS with REST fallback)
10. **Billing & Invoicing** (`BigDecimal` math, snapshot pricing, OpenPDF A4 tax invoice PDF, simulated offline payment recording)
11. **Digital Service History** (derived directly from live service records)
12. **Automated Maintenance Reminders** (Spring Scheduler with duplicate-notification guards)
13. **Feedback, Notifications, Analytics & Audit Logs** (Recharts dashboards, CSV export, immutable security trail)

## 3. Verification Summary
- Backend `mvn package`: **7/7 tests passed** (0 failures, 0 errors, 0 skipped); executable JAR built at `backend/target/autocare360-backend-1.0.0.jar`.
- Frontend `typecheck`, `lint`, `vitest` (**4/4 passed**), `vite build`: **all passed with 0 errors**.
- Live Runtime Verification: **13/13 live API steps passed**, 23/23 Vite-proxied role endpoints returned `success=true`, and live STOMP WebSocket connected cleanly (`CONNECT(1)-CONNECTED(1)`).
- Docker Compose YAML: `docker compose config --quiet` validated with exit code `0`.
- Documentation: 20 files in `docs/` including SRS, architecture, ER diagram, workflow sequences, 32 viva Q&As, demo walkthrough, and weekly review.
- DevOps: Multi-stage Dockerfiles, Nginx proxy, `docker-compose.yml`, GitHub Actions CI, and Postman collection.

## 4. Known Limitations & Notes
- External email/SMS gateways and live online payment gateways are intentionally not integrated so the system runs 100% locally with zero paid services. Payment recording explicitly marks entries as `simulated = true`.
- Live Docker container build/run could not be executed in this session because the Docker Desktop daemon was not running.
- Run `docker compose up --build` (or local MySQL + `mvn spring-boot:run` + `npm run dev`) to execute the complete live browser demo.
