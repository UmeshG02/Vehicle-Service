# AutoCare360 — End-to-End Demo Walkthrough

1. Open `http://localhost:5173` (or `:3000` in Docker). Explore the live service categories loaded from `/api/v1/service-types`.
2. Register a **new customer** at `/register` and log in automatically.
3. Add a vehicle in **My Vehicles** (note registration normalization, e.g. `ka 01 ab 1234` → `KA01AB1234`).
4. Complete the 5-step **Book Service** wizard for a future date and available slot.
5. Sign out and log in as **Service Advisor** (`advisor@autocare360.example` / dev demo password).
6. In **Appointments & Check-In**, confirm the booking, then **Check In & Open SR** with current mileage.
7. In **Service Requests**, click **Job Card** to save and display the PII-free QR code.
8. Click **Estimate** and submit labor + part items for customer approval.
9. Switch back to **Customer** → **Track Service**, inspect the itemized estimate, and click **Approve Estimate**.
10. Switch back to **Service Advisor** → **Service Requests**, click **Assign**, and pick a recommended mechanic.
11. Log in as that **Mechanic** (`mechanic@autocare360.example`), click **Start Work**, tick mandatory checklist items, click **Request Part** to consume stock, then **Complete & Submit QC**.
12. Log in as **Service Advisor**, pass **QC Check**, click **Generate Invoice**, and review the calculated totals.
13. Open **Billing & Payments**, download the A4 **PDF**, and record payment (offline/simulated).
14. Return to **Service Requests** and click **Deliver Vehicle** (automatically generates the next maintenance reminder).
15. Log in as **Customer** to verify **Service History**, **Maintenance Reminders**, and submit **Feedback**.
16. Log in as **Admin** (`admin@autocare360.example`) to inspect updated revenue KPIs, charts, low-stock alerts, audit logs, and CSV exports.
