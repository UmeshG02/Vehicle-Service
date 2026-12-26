# AutoCare360 — Requirements & SRS

## 1. Functional Requirements
- **FR-01 Authentication & RBAC**: 4 roles (`CUSTOMER`, `SERVICE_ADVISOR`, `MECHANIC`, `ADMIN`), customer self-registration (never privileged), JWT in memory, rotating HttpOnly refresh cookies, CSRF protection, BCrypt hashing, rate limiting, account activation/deactivation.
- **FR-02 Vehicle Management**: Normalized unique registration numbers, multi-vehicle support per customer, edit, odometer tracking, archival instead of destructive deletion when historical records exist.
- **FR-03 Appointment Booking**: 5-step stepper, past-date rejection, operating hours enforcement, slot capacity locking (`PESSIMISTIC_WRITE`), cancellation & rescheduling.
- **FR-04 Service Advisor & Job Cards**: Confirm/reject/check-in, service request creation (`SR-YYYY-XXXXXX`), digital job cards with QR payload (`AUTOCARE360:SR-...`), quality inspection.
- **FR-05 Estimates & Approvals**: Multi-item labor/part/additional estimates with revision history; approval required before work begins or when estimate increases.
- **FR-06 Mechanic Assignment & Tasks**: Smart recommendation based on availability, specialization, and workload capacity; mandatory checklist enforcement before completion.
- **FR-07 Spare Parts Inventory**: SKU uniqueness, `STOCK_IN`, `RESERVATION`, `RESERVATION_RELEASE`, `STOCK_OUT`, `RETURN`, `ADJUSTMENT` ledger, idempotent consumption, low-stock alerts, non-negative stock invariants.
- **FR-08 Real-Time Tracking**: Authenticated STOMP WebSocket + SockJS with per-topic authorization and REST fallback.
- **FR-09 Billing & PDF**: `BigDecimal` calculations, historical price snapshots, duplicate invoice/payment prevention, OpenPDF A4 invoice generation, simulated offline payment recording.
- **FR-10 Digital Service History & Reminders**: Chronological history generated from live records; Spring Scheduler evaluates `UPCOMING` / `DUE` / `OVERDUE` reminders without duplicates.
- **FR-11 Feedback & Notifications**: Single owner review per delivered service; persistent in-app notification center with live badge.
- **FR-12 Admin Analytics & Audit Logs**: Real SQL/JPA aggregations rendered via Recharts, CSV export, immutable audit trail.

## 2. Non-Functional Requirements
- Security: No plaintext passwords, no hardcoded secrets, OWASP headers, parameterized JPA queries, ownership checks.
- Reliability: Transactional integrity (`@Transactional`), optimistic locking (`@Version`), pessimistic slot locking.
- Usability: Responsive mobile-first customer portal and productivity-oriented staff portals.
- Maintainability: Layered modular monolith, DTO separation, Flyway versioned migrations, OpenAPI/Swagger documentation.
