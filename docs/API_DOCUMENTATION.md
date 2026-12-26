# AutoCare360 — REST API Documentation

Base URL: `/api/v1` · Interactive OpenAPI UI: `/swagger-ui/index.html`

All endpoints return a consistent envelope:
```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "timestamp": "2026-12-26T10:00:00Z"
}
```
Validation failures return HTTP `400` with a field-level `errors` map.

## Endpoints Summary
- **Auth**: `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/csrf`, `GET /auth/me`, `PATCH /auth/change-password`
- **Users & Admin**: `GET /users/me`, `PUT /users/me`, `GET /customers`, `GET /admin/users`, `POST /admin/staff`, `PATCH /admin/users/{id}/status`, `GET /admin/audit-logs`, `GET /admin/settings`, `PUT /admin/settings/{key}`
- **Vehicles**: `POST /vehicles`, `GET /vehicles`, `GET /vehicles/{id}`, `PUT /vehicles/{id}`, `DELETE /vehicles/{id}` (archives if history exists), `GET /vehicles/{id}/history`
- **Service Types**: `GET /service-types`, `GET /service-types/{id}`, `POST /service-types`, `PUT /service-types/{id}`, `PATCH /service-types/{id}/status`
- **Appointments**: `GET /appointments/available-slots?date=YYYY-MM-DD`, `POST /appointments`, `GET /appointments`, `GET /appointments/{id}`, `PATCH /appointments/{id}/confirm|reject|cancel|reschedule|check-in`
- **Service Requests**: `POST /service-requests`, `GET /service-requests`, `GET /service-requests/{id}`, `PATCH /service-requests/{id}/assign|status`, `GET /service-requests/{id}/timeline`, `POST /service-requests/{id}/tasks`, `PATCH /service-requests/{id}/tasks/{taskId}`, `POST /service-requests/{id}/quality-check`
- **Job Cards & Estimates**: `POST|GET /service-requests/{id}/job-card`, `POST|GET /service-requests/{id}/estimates`, `PATCH /estimates/{id}/approve|reject`
- **Mechanics**: `GET /mechanics`, `GET /mechanics/available`, `GET /mechanics/me/jobs`, `GET /mechanics/{id}`, `PATCH /mechanics/{id}/availability`
- **Inventory**: `GET|POST /parts`, `GET /parts/low-stock`, `GET /parts/suppliers`, `GET|PUT /parts/{id}`, `POST /parts/{id}/stock-adjustments`, `GET /parts/{id}/transactions`, `GET|POST /service-requests/{id}/parts`, `POST /service-requests/{id}/parts/return`
- **Billing**: `POST /service-requests/{id}/invoice`, `GET /invoices`, `GET /invoices/{id}`, `GET /invoices/{id}/pdf`, `GET|POST /invoices/{id}/payments`
- **Reminders, Feedback & Notifications**: `GET|POST /reminders`, `PATCH /reminders/{id}/status`, `POST /reminders/process-scheduled`, `GET|POST /feedback`, `PUT /feedback/{id}`, `GET /notifications`, `GET /notifications/unread-count`, `PATCH /notifications/{id}/read`, `PATCH /notifications/read-all`
- **Reports**: `GET /reports/customer-dashboard`, `GET /reports/dashboard`, `GET /reports/revenue|services|mechanics|inventory|feedback`, `GET /reports/export?type=services|revenue|inventory`
