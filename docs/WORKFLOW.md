# AutoCare360 — Workflow & Sequence Diagrams

## Complete Service Lifecycle
```mermaid
flowchart LR
    A["Register & Add Vehicle"] --> B["Book Appointment"]
    B --> C["Advisor Confirm"]
    C --> D["Vehicle Check-In"]
    D --> E["SR & Job Card"]
    E --> F["Cost Estimate"]
    F --> G["Customer Approval"]
    G --> H["Assign Mechanic"]
    H --> I["In Progress & Parts"]
    I --> J["Service Completed"]
    J --> K["Quality Inspection"]
    K --> L["Invoice & PDF"]
    L --> M["Payment Recording"]
    M --> N["Vehicle Delivery"]
    N --> O["History, Reminder & Feedback"]
```

## Authentication Sequence
```mermaid
sequenceDiagram
    participant U as Browser SPA
    participant A as AuthController
    participant D as MySQL
    U->>A: POST /api/v1/auth/login
    A->>D: Verify BCrypt password + role
    A->>D: Store SHA-256 refresh token
    A-->>U: 200 OK (JWT in body + HttpOnly refresh & XSRF cookies)
    Note over U: Access token kept in JS memory only
    U->>A: POST /api/v1/auth/refresh (Cookie + X-XSRF-TOKEN)
    A->>D: Revoke old token & rotate new token
    A-->>U: New JWT access token + rotated cookie
```

## Real-Time Service Status Sequence
```mermaid
sequenceDiagram
    participant M as Mechanic / Advisor
    participant S as ServiceRequestService
    participant DB as MySQL
    participant WS as STOMP Broker
    participant C as Customer UI
    M->>S: PATCH /service-requests/{id}/status
    S->>S: Validate state transition & business rules
    S->>DB: Persist SR + StatusHistory + Notification
    DB-->>S: Commit Transaction
    S->>WS: afterCommit() publish to /topic/service-requests/{id}
    WS-->>C: Live Timeline & Toast Update
```

## Appointment Booking, Mechanic Assignment, Inventory & Billing Workflows
```mermaid
flowchart TD
    B1["Select Date & Slot"] --> B2["Acquire PESSIMISTIC_WRITE Lock on Slot"]
    B2 --> B3{"Capacity Available?"}
    B3 -->|Yes| B4["Increment booked_count & Create PENDING Appointment"]
    B3 -->|No| B5["Return 409 Conflict"]

    M1["Approved SR"] --> M2["Score Mechanics by Specialization + Load"]
    M2 --> M3["Validate Availability & max_active_jobs"]
    M3 --> M4["Assign Mechanic & Notify"]

    I1["Part Request + Idempotency Key"] --> I2{"Already Processed?"}
    I2 -->|Yes| I3["Return Existing Usage"]
    I2 -->|No| I4["Check Unreserved Stock >= Qty"]
    I4 -->|Yes| I5["Deduct Stock + Snapshot Price + Ledger Entry"]
    I4 -->|No| I6["Return 409 Conflict"]
```
