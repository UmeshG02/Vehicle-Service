# AutoCare360 — Module Split-Up

| # | Module | Primary Role(s) | Backend Package / Controller | Frontend Route(s) |
|---|--------|-----------------|------------------------------|-------------------|
| 1 | Authentication & RBAC | All | `AuthController`, `AuthService` | `/login`, `/register` |
| 2 | Vehicle Management | Customer, Advisor, Admin | `VehicleController`, `VehicleService` | `/customer/vehicles` |
| 3 | Service Catalog | Public, Admin | `ServiceTypeController` | `/`, `/admin/service-types` |
| 4 | Appointment Booking | Customer, Advisor, Admin | `AppointmentController`, `AppointmentService` | `/customer/book`, `/customer/appointments`, `/advisor/appointments` |
| 5 | Service Requests & Job Cards | Advisor, Mechanic, Admin | `ServiceRequestController`, `JobCardEstimateService` | `/advisor/requests` |
| 6 | Cost Estimates & Approval | Advisor, Customer | `ServiceRequestController`, `JobCardEstimateService` | `/customer/track/:id` |
| 7 | Mechanic Assignment & Jobs | Advisor, Mechanic | `MechanicController`, `MechanicService` | `/mechanic/*` |
| 8 | Spare Parts Inventory | Admin, Advisor, Mechanic | `InventoryController`, `InventoryService` | `/admin/inventory`, `/advisor/inventory` |
| 9 | Real-Time Tracking | Customer, Staff | `WebSocketAuthInterceptor`, `RealtimeEventPublisher` | `/customer/track/:id` |
| 10 | Billing, PDF & Payments | Advisor, Admin, Customer | `BillingController`, `BillingService`, `InvoicePdfService` | `/customer/invoices`, `/advisor/billing`, `/admin/billing` |
| 11 | Digital Service History | Customer, Staff | `VehicleController` (`/history`) | `/customer/history` |
| 12 | Maintenance Reminders | Customer, Admin, Scheduler | `ReminderFeedbackNotificationController`, `ReminderService` | `/customer/reminders`, `/admin/reminders` |
| 13 | Feedback, Notifications, Reports & Audit | All / Admin | `FeedbackService`, `ReportController`, `UserAdminController` | `/customer/feedback`, `/admin/reports`, `/admin/audit-logs` |
