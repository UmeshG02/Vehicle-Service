# AutoCare360 — Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : "has"
    USERS ||--o| MECHANIC_PROFILES : "has profile"
    USERS ||--o{ VEHICLES : "owns"
    USERS ||--o{ APPOINTMENTS : "books"
    USERS ||--o{ SERVICE_REQUESTS : "advises (advisor_id)"
    USERS ||--o{ SERVICE_REQUESTS : "assigned (mechanic_id)"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ AUDIT_LOGS : "performs"

    VEHICLES ||--o{ APPOINTMENTS : "scheduled for"
    VEHICLES ||--o{ SERVICE_REQUESTS : "serviced in"
    VEHICLES ||--o{ MAINTENANCE_REMINDERS : "tracks"

    SERVICE_TYPES ||--o{ APPOINTMENTS : "categorizes"
    APPOINTMENT_SLOTS ||--o{ APPOINTMENTS : "allocates"
    APPOINTMENTS ||--o| SERVICE_REQUESTS : "creates"

    SERVICE_REQUESTS ||--o| JOB_CARDS : "documents"
    SERVICE_REQUESTS ||--o{ SERVICE_ESTIMATES : "has revisions"
    SERVICE_ESTIMATES ||--o{ ESTIMATE_ITEMS : "contains"
    SERVICE_REQUESTS ||--o{ SERVICE_TASKS : "tracks"
    SERVICE_REQUESTS ||--o{ PARTS_USAGE : "consumes"
    SERVICE_REQUESTS ||--o{ SERVICE_STATUS_HISTORY : "logs"
    SERVICE_REQUESTS ||--o| INVOICES : "billed by"
    SERVICE_REQUESTS ||--o| FEEDBACK : "rated by"

    SUPPLIERS ||--o{ SPARE_PARTS : "supplies"
    SPARE_PARTS ||--o{ PARTS_USAGE : "used in"
    SPARE_PARTS ||--o{ INVENTORY_TRANSACTIONS : "ledger"

    INVOICES ||--o{ INVOICE_ITEMS : "itemizes"
    INVOICES ||--o{ PAYMENTS : "settled by"
```

All 25 relational tables use InnoDB, explicit foreign keys, unique constraints on natural/reference keys, `DECIMAL(12,2)` for currency, and indexed filter columns. See [DATABASE_DESIGN.md](DATABASE_DESIGN.md) for full column specifications.
