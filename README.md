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
Enabled only when `AUTOCARE_SEED_ENABLED=true`. **Never enabled in `prod`.**

All seeded demo accounts share the configurable development password set by `AUTOCARE_DEMO_PASSWORD` (default in `application-dev.yml`: **`AutoCare@2026`**).

### Primary Portal Accounts
| Role | Name | Email | Password (`dev` default) |
|------|------|-------|--------------------------|
| Admin | Arjun Mehta | `admin@autocare360.example` | `AutoCare@2026` |
| Service Advisor | Priya Nair | `advisor@autocare360.example` | `AutoCare@2026` |
| Mechanic | Vikram Sharma | `mechanic@autocare360.example` | `AutoCare@2026` |
| Customer | Ananya Iyer | `customer@autocare360.example` | `AutoCare@2026` |

### All Seeded Accounts (18 Total)
| Role | Name | Email | Extra Info | Password (`dev` default) |
|------|------|-------|------------|--------------------------|
| Admin | Arjun Mehta | `admin@autocare360.example` | Bengaluru HQ | `AutoCare@2026` |
| Service Advisor | Priya Nair | `advisor@autocare360.example` | Indiranagar Bay 1 | `AutoCare@2026` |
| Service Advisor | Rohan Kulkarni | `advisor2@autocare360.example` | Indiranagar Bay 2 | `AutoCare@2026` |
| Mechanic | Vikram Sharma | `mechanic@autocare360.example` | `MEC-101` · Engine Repair (8y) | `AutoCare@2026` |
| Mechanic | Suresh Babu | `suresh.mec@autocare360.example` | `MEC-102` · Brake Systems (6y) | `AutoCare@2026` |
| Mechanic | Imran Khan | `imran.mec@autocare360.example` | `MEC-103` · Electrical Systems (7y) | `AutoCare@2026` |
| Mechanic | Deepak Verma | `deepak.mec@autocare360.example` | `MEC-104` · AC Systems (5y) | `AutoCare@2026` |
| Mechanic | Karthik Reddy | `karthik.mec@autocare360.example` | `MEC-105` · EV Maintenance (4y) | `AutoCare@2026` |
| Customer | Ananya Iyer | `customer@autocare360.example` | `+91 9810000001` | `AutoCare@2026` |
| Customer | Rahul Deshmukh | `rahul.d@autocare360.example` | `+91 9810000002` | `AutoCare@2026` |
| Customer | Meera Krishnan | `meera.k@autocare360.example` | `+91 9810000003` | `AutoCare@2026` |
| Customer | Siddharth Jain | `siddharth.j@autocare360.example` | `+91 9810000004` | `AutoCare@2026` |
| Customer | Kavitha Rao | `kavitha.r@autocare360.example` | `+91 9810000005` | `AutoCare@2026` |
| Customer | Nikhil Gupta | `nikhil.g@autocare360.example` | `+91 9810000006` | `AutoCare@2026` |
| Customer | Divya Menon | `divya.m@autocare360.example` | `+91 9810000007` | `AutoCare@2026` |
| Customer | Varun Kapoor | `varun.k@autocare360.example` | `+91 9810000008` | `AutoCare@2026` |
| Customer | Sneha Patel | `sneha.p@autocare360.example` | `+91 9810000009` | `AutoCare@2026` |
| Customer | Aditya Joshi | `aditya.j@autocare360.example` | `+91 9810000010` | `AutoCare@2026` |

### Default Local Infrastructure Credentials (override via `.env` / environment variables)
| Service / Config | Username / Key | Dev Default |
|------------------|----------------|-------------|
| Local MySQL (`application-dev.yml`) | `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` (override for your machine) |
| Docker MySQL Root (`docker-compose.yml`) | `MYSQL_ROOT_PASSWORD` | `AutoCareRoot@2026` |
| Docker MySQL App User (`docker-compose.yml`) | `MYSQL_USER` / `MYSQL_PASSWORD` | `autocare_user` / `AutoCareDb@2026` |
| Postman Collection Variable | `demoPassword` | `AutoCare@2026` |

> **Security Note:** Change all passwords and set a strong `JWT_SECRET` in `.env` before deploying anywhere beyond local development.
>
> **Simulated Payments Notice**: Payment recording supports offline/simulated methods (`CASH`, `UPI`, `CARD`, `BANK_TRANSFER`). No live external payment gateway is connected.

## Documentation & Postman
- All academic docs (SRS, Architecture, ER Diagram, API Docs, Security, Test Cases, Viva Questions, Final Report, Demo Walkthrough, Weekly Review) live in [`docs/`](docs/).
- Import [`postman/AutoCare360.postman_collection.json`](postman/AutoCare360.postman_collection.json) into Postman.
