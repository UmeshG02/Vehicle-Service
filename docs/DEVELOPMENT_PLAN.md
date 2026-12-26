# AutoCare360 — Development Plan

Project Deadline: **31 December 2026**

## Phase Schedule
| Phase | Target Date | Scope | Status |
|-------|-------------|-------|--------|
| Phase 1 — Foundation | 26 Dec 2026 | Workspace check, architecture docs, Flyway MySQL schema (25 tables), Spring Security + JWT + Refresh cookies + Rate limiting, Seed data, React/Vite/Tailwind foundation | In Progress |
| Phase 2 — Customer Modules | 27 Dec 2026 | Landing page, Auth pages, Customer dashboard, Vehicle CRUD/archive/history, Service categories, 5-step Appointment Booking | Pending |
| Phase 3 — Staff Operations | 28 Dec 2026 | Service Advisor dashboard, Appointment approval/reschedule/check-in, Job cards + QR, Estimates + revisions, Mechanic recommendations & assignment, Mechanic dashboard, Inventory management | Pending |
| Phase 4 — Service & Billing | 29 Dec 2026 | Centralized state machine, Service tasks, Spare parts reservation/issue/return, Real-time WebSocket tracking, Quality inspection, Invoice generation + OpenPDF A4 PDF, Payments, Delivery, Digital Service History | Pending |
| Phase 5 — Additional Mandatory Features | 30 Dec 2026 | Automated maintenance reminders (Scheduler), Customer feedback, Persistent + live notifications, Admin analytics (Recharts + CSV export), Audit logs, Settings | Pending |
| Phase 6 — Final Verification | 31 Dec 2026 | Unit/Integration/E2E tests, Frontend lint/tsc/vitest/build, Dockerfiles + Compose + Nginx proxy, GitHub Actions CI/CD, Postman collection, Academic docs, Demo walkthrough | Pending |

## Engineering Decisions
1. **No Lombok**: Explicit Java getters/setters on JPA entities and Java 21 `record` DTOs avoid Java 21 annotation-processing quirks and improve readability for academic review.
2. **Cookie + In-Memory JWT Auth**: Access tokens stay strictly in memory (15 min TTL); refresh tokens are SHA-256 hashed in MySQL and issued as `HttpOnly`, `SameSite=Lax` cookies with double-submit CSRF token validation on refresh/logout.
3. **Dual Profile Testing**: Production and local dev use MySQL 8 with Flyway migrations and `hibernate.ddl-auto=validate`; unit/MockMvc integration tests run fast against H2 in MySQL compatibility mode.
4. **Simulated Payments**: Payment recording clearly labels recorded offline/simulated payment methods (Cash, UPI, Card, Bank Transfer) — no fake payment gateway.
5. **QR Codes**: Encodes only the opaque service request reference (`SR-2026-0001`) and authenticated route path — zero customer PII inside the QR payload.
