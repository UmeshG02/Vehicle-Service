# Database Directory

This folder documents the MySQL 8 schema strategy for **AutoCare360**.

- Active version-controlled Flyway migrations live in:
  `backend/src/main/resources/db/migration/V1__init_schema.sql`
- Hibernate runs with `spring.jpa.hibernate.ddl-auto: validate` in both `dev` and `prod` profiles.
- Automated development seed data runs idempotently via `DataSeeder` only when `AUTOCARE_SEED_ENABLED=true` (`dev` profile). Never enable in production.
- See [../docs/DATABASE_DESIGN.md](../docs/DATABASE_DESIGN.md) and [../docs/ER_DIAGRAM.md](../docs/ER_DIAGRAM.md).
