# AutoCare360 — Vehicle Service and Maintenance Management System

A production-style, modular monolithic full-stack platform connecting **Customers**, **Service Advisors**, **Mechanics**, and **Administrators** across the complete automobile service center lifecycle.

## Technology Stack
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router v6, Axios, TanStack Query, React Hook Form, Zod, Recharts, Lucide React, Framer Motion, Sonner, STOMP.js / SockJS
- **Backend**: Java 21, Spring Boot 3.3.5, Maven, Spring Security (JWT + HttpOnly refresh cookie rotation + CSRF double-submit + login rate limiting), Spring Data JPA, Hibernate (`ddl-auto=validate`), Flyway, WebSocket/STOMP, Spring Scheduler, Spring Boot Actuator, Springdoc OpenAPI / Swagger, OpenPDF (A4 PDF invoices), ZXing (QR job cards)
- **Database**: MySQL 8 (25 normalized relational tables with FKs, unique constraints, indexes, optimistic & pessimistic concurrency controls)
- **DevOps & Testing**: Docker, Docker Compose, Nginx, GitHub Actions CI/CD, JUnit 5, MockMvc, Vitest, React Testing Library, Postman

## Quick Start (Docker Compose)
```bash
cp .env.example .env
# Edit .env with your own local passwords & JWT secret
docker compose up --build
```

## Access URLs
| Service | URL |
|---------|-----|
| Frontend (Docker) | http://localhost:3000 |
| Frontend (Vite Dev) | http://localhost:5173 |
| Backend REST API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Actuator Health | http://localhost:8080/actuator/health |

## Manual Local Development
### Backend
Ensure MySQL 8 is running locally (default `jdbc:mysql://localhost:3306/autocare360`), then:
```bash
cd backend
# Set DB_USERNAME / DB_PASSWORD / AUTOCARE_DEMO_PASSWORD as needed
mvn spring-boot:run
```

### Frontend
```bash
cd frontend
npm install
npm run dev
```

## Development Demo Credentials (`dev` profile only)
Enabled only when `AUTOCARE_SEED_ENABLED=true`. Never enabled in `prod`.
- **Default dev password**: configured via `AUTOCARE_DEMO_PASSWORD` (default in `application-dev.yml`: `AutoCare@2026`)
- **Admin**: `admin@autocare360.example`
- **Service Advisor**: `advisor@autocare360.example`
- **Mechanic**: `mechanic@autocare360.example`
- **Customer**: `customer@autocare360.example`

> **Simulated Payments Notice**: Payment recording supports offline/simulated methods (`CASH`, `UPI`, `CARD`, `BANK_TRANSFER`). No live external payment gateway is connected.

## Documentation & Postman
- All academic docs (SRS, Architecture, ER Diagram, API Docs, Security, Test Cases,Viva Questions, Final Report, Demo Walkthrough, Weekly Review) live in [`docs/`](docs/).
- Import [`postman/AutoCare360.postman_collection.json`](postman/AutoCare360.postman_collection.json) into Postman.
