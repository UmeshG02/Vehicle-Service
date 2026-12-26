# AutoCare360 — Test Cases Matrix

| ID | Scenario | Expected Result | Verified By |
|----|----------|-----------------|-------------|
| TC-01 | Customer registration & login | 201 Created / 200 OK with JWT | `AutoCare360IntegrationTest` |
| TC-02 | Invalid credentials | 401 Unauthorized | `AutoCare360IntegrationTest` |
| TC-03 | Customer calls admin endpoint | 403 Forbidden | `AutoCare360IntegrationTest` |
| TC-04 | Vehicle registration normalizes reg number | `ka 01 xy 9988` → `KA01XY9988` | `AutoCare360IntegrationTest` |
| TC-05 | Duplicate vehicle registration | 409 Conflict | `AutoCare360IntegrationTest` |
| TC-06 | Customer B reads Customer A vehicle | 403 Forbidden | `AutoCare360IntegrationTest` |
| TC-07 | Booking past appointment date | 400 Bad Request | `AutoCare360IntegrationTest` |
| TC-08 | Advisor confirm & check-in | Status `CONFIRMED` → `CHECKED_IN` | `AutoCare360IntegrationTest` |
| TC-09 | Job card QR generation | PNG base64 data URL returned | `AutoCare360IntegrationTest` |
| TC-10 | Valid & invalid status transitions | Invalid rejected with 400 | `ServiceStatusTransitionValidatorTest` & Integration |
| TC-11 | Estimate creation & customer approval | Exact `BigDecimal` total & `APPROVED` | `AutoCare360IntegrationTest` |
| TC-12 | Mechanic assignment & work start | Capacity checked, `ASSIGNED` → `IN_PROGRESS` | `AutoCare360IntegrationTest` |
| TC-13 | Idempotent spare parts consumption | Duplicate key deducts stock only once | `AutoCare360IntegrationTest` |
| TC-14 | Insufficient inventory | 409 Conflict | `AutoCare360IntegrationTest` |
| TC-15 | Complete with unfinished mandatory task | 400 Bad Request | `AutoCare360IntegrationTest` |
| TC-16 | Invoice calculation & duplicate prevention | 3658.00 exact; 2nd call returns 409 | `AutoCare360IntegrationTest` |
| TC-17 | OpenPDF A4 invoice generation | 200 OK `application/pdf` bytes | `AutoCare360IntegrationTest` |
| TC-18 | Partial payment blocks delivery | 400 Bad Request until settled | `AutoCare360IntegrationTest` |
| TC-19 | Full payment & delivery | 200 OK `DELIVERED` + reminder created | `AutoCare360IntegrationTest` |
| TC-20 | Feedback once; duplicate rejected | 201 Created; 2nd returns 409 | `AutoCare360IntegrationTest` |
| TC-21 | Admin analytics real revenue | `monthlyRevenue == 3658.0` | `AutoCare360IntegrationTest` |
| TC-22 | Frontend landing page renders | Brand, Sign In & Register links present | `App.test.tsx` (Vitest) |
