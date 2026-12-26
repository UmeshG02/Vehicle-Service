# AutoCare360 — Security Design

1. **Password Storage**: BCrypt with cost factor 12; password hashes are never mapped into DTO responses or audit logs.
2. **Access Tokens**: Short-lived HMAC-SHA256 JWT (15 min default) stored strictly in JavaScript memory (never `localStorage`).
3. **Refresh Tokens**: Cryptographically random opaque tokens stored hashed (SHA-256) in `refresh_tokens`, delivered in `HttpOnly`, `SameSite=Lax` cookies (`Secure` configurable via `COOKIE_SECURE`). Rotating on every refresh; replay of a revoked token invalidates all active tokens for that user.
4. **CSRF Protection**: Cookie-authenticated endpoints (`/auth/refresh`, `/auth/logout`) enforce double-submit CSRF cookie verification (`XSRF-TOKEN` cookie vs `X-XSRF-TOKEN` header). Bearer-authenticated REST calls are stateless.
5. **Login Rate Limiting**: Sliding-window rate limiter keyed by `clientIp|email`, returning `429 Too Many Requests` when exceeded.
6. **Backend RBAC & Ownership**: Spring Security `@PreAuthorize` enforces roles; service methods independently check resource ownership (customers only see their vehicles/bookings/invoices/feedback; mechanics only access assigned jobs).
7. **WebSocket Security**: `WebSocketAuthInterceptor` requires JWT on STOMP `CONNECT` and authorizes every `SUBSCRIBE` destination against user role and ownership.
8. **HTTP Headers & CORS**: `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, Referrer-Policy `strict-origin-when-cross-origin`, restricted CORS allow-list.
9. **QR Code Privacy**: Job card QR encodes only `AUTOCARE360:SR-YYYY-XXXXXX` — zero customer name, phone, email, or auth bypass token.
10. **Secrets Management**: Environment variables with `.env.example` placeholder template; production profile disables demo seeding and requires explicit `JWT_SECRET` and DB credentials.
