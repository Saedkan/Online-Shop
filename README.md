# Online Shop

Order management & marketplace application built with **Java 21**, **Spring Boot 3.4.5**, **PostgreSQL 16**, **Flyway**, **JWT Security**, and **Docker Compose**.

## Order Lifecycle & Roles

`CATALOG → CART → PAID → SHIPPED → DELIVERED`

- **USER** (public registration via `/api/v1/auth/register`): browses marketplace catalog on Home, adds items to cart (`CATALOG → CART`), enters required `deliveryAddress`, pays (`CART → PAID`), and views own orders in Panel.
- **CLERK** (created by Manager in Admin Panel): views all orders in Panel and confirms shipment (`PAID → SHIPPED`).
- **MANAGER** (initial bootstrap account or `DEV_MANAGER_PASSWORD`, plus staff management in Admin Panel): views all orders, completes delivery (`SHIPPED → DELIVERED`), adds/edits catalog products, and creates `CLERK` / `MANAGER` accounts.

## Quick Start with Docker Compose (Recommended)

1. Create `.env` from the template and set a strong `CSS_DB_PASSWORD` and `CSS_JWT_SECRET` (32+ characters):

```bash
cp .env.example .env
```

2. Build and start **PostgreSQL 16** (with Flyway migrations `V1`–`V5`) and the hardened **Spring Boot** container on `http://127.0.0.1:8080/`:

```bash
docker compose up --build -d
```

Check application logs or health:

```bash
docker compose logs -f app
curl http://localhost:8080/actuator/health
```

## Local Development with Maven + PostgreSQL

Start PostgreSQL only, verify tests, and run the Spring Boot app locally:

```bash
docker compose up -d postgres
mvn -B -ntp verify
mvn spring-boot:run
```

## Database Migrations (Flyway)

- `V1__create_shop_order.sql` — `shop_order` base table
- `V2__create_users_table.sql` — `app_user` table
- `V3__create_user_roles.sql` — `app_user_role` table
- `V4__add_order_description.sql` — `description` column
- `V5__marketplace_and_roles.sql` — `USER` role, `CATALOG`/`SHIPPED`/`DELIVERED` statuses, `delivery_address`, `catalog_product` (with starter catalog seed), and `shop_order_item`
