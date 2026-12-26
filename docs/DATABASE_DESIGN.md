# AutoCare360 — Database Design

All tables reside in MySQL 8 (`InnoDB`, `utf8mb4_unicode_ci`), managed via Flyway migration `backend/src/main/resources/db/migration/V1__init_schema.sql`. Hibernate runs in `validate` mode.

| # | Table | Purpose | Key Constraints / Indexes |
|---|-------|---------|---------------------------|
| 1 | `users` | All 4 roles | UNIQUE(`email`), idx(`role`,`active`) |
| 2 | `refresh_tokens` | Rotating hashed refresh tokens | UNIQUE(`token_hash`), FK(`user_id`) |
| 3 | `mechanic_profiles` | Specialization & job capacity | UNIQUE(`user_id`,`employee_id`), FK(`user_id`) |
| 4 | `vehicles` | Registered customer vehicles | UNIQUE(`registration_number`), FK(`owner_id`) |
| 5 | `service_types` | Service catalog & pricing | UNIQUE(`name`), idx(`active`) |
| 6 | `appointment_slots` | Capacity-controlled hourly slots | UNIQUE(`slot_date`,`start_time`), `@Version` |
| 7 | `appointments` | Customer bookings | UNIQUE(`booking_reference`), FKs |
| 8 | `service_requests` | Core lifecycle record | UNIQUE(`request_number`,`appointment_id`), `@Version` |
| 9 | `job_cards` | Digital job card + QR payload | UNIQUE(`job_card_number`,`service_request_id`) |
| 10 | `service_estimates` | Revisioned cost estimates | UNIQUE(`service_request_id`,`revision_number`) |
| 11 | `estimate_items` | Estimate line items | FK(`estimate_id`) |
| 12 | `service_tasks` | Mandatory/optional checklist | FK(`service_request_id`) |
| 13 | `suppliers` | Parts vendors | UNIQUE(`name`) |
| 14 | `spare_parts` | Parts catalog & stock counts | UNIQUE(`sku`), `@Version` |
| 15 | `parts_usage` | Snapshot-priced job consumption | UNIQUE(`idempotency_key`), FKs |
| 16 | `inventory_transactions` | Immutable stock ledger | FKs, idx(`created_at`) |
| 17 | `service_status_history` | Complete status audit timeline | FK(`service_request_id`) |
| 18 | `invoices` | Finalized tax invoices | UNIQUE(`invoice_number`,`service_request_id`), `@Version` |
| 19 | `invoice_items` | Itemized tax lines | FK(`invoice_id`) |
| 20 | `payments` | Offline/simulated payments | UNIQUE(`payment_reference`,`idempotency_key`) |
| 21 | `maintenance_reminders` | Scheduled maintenance | UNIQUE(`vehicle_id`,`reminder_type`,`due_date`) |
| 22 | `notifications` | In-app notification inbox | idx(`user_id`,`read_flag`) |
| 23 | `feedback` | Post-delivery ratings | UNIQUE(`service_request_id`) |
| 24 | `audit_logs` | Sensitive action trail | idx(`action`,`entity_type`,`created_at`) |
| 25 | `system_settings` | Configurable runtime rules | UNIQUE(`setting_key`) |
