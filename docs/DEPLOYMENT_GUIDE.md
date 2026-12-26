# AutoCare360 — Deployment Guide

## Option A: Docker Compose (Recommended)
1. Copy environment template: `cp .env.example .env`
2. Set strong values for `MYSQL_ROOT_PASSWORD`, `MYSQL_PASSWORD`, and `JWT_SECRET`.
3. Build & start: `docker compose up --build -d`
4. Verify:
   - Frontend: `http://localhost:3000`
   - Backend Health: `http://localhost:8080/actuator/health`
   - Swagger UI: `http://localhost:8080/swagger-ui/index.html`

> Note: Inside `docker-compose.yml`, MySQL is exposed on host port `3307` to avoid conflicting with any locally installed MySQL server on port `3306`.

## Option B: Manual Local Execution
### Backend
1. Ensure MySQL 8 is running on `localhost:3306`.
2. Export `DB_USERNAME`, `DB_PASSWORD`, and `AUTOCARE_DEMO_PASSWORD`.
3. Run:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   Flyway automatically applies `V1__init_schema.sql` and `DataSeeder` seeds realistic dev records if the database is empty.

### Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`. Vite proxies `/api` and `/ws` directly to `http://localhost:8080`.
