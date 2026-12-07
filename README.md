# MeterFlow — CSE 444 Project 2

A starter implementation of a usage-based billing engine built with Java 21, Spring Boot 4.0.0, Maven and PostgreSQL.

## Requirements
- JDK 21
- Maven 3.9+ (or use the VS Code Java extensions)
- Docker Desktop (recommended for PostgreSQL)

## Run in VS Code
1. Extract this folder and open `MeterFlow` in VS Code.
2. Install **Extension Pack for Java** and **Spring Boot Extension Pack**.
3. Start PostgreSQL: `docker compose up -d db`
4. Run the app from `MeterFlowApplication.java`, or run `mvn spring-boot:run`.
5. Open http://localhost:8080 for the dashboard.
6. Open http://localhost:8080/swagger-ui.html for API documentation.

Default demo login: `admin` / `change-me-now`. Change this before any public deployment using `METERFLOW_ADMIN_PASSWORD`.

## Run everything with Docker
`docker compose up --build`

## API workflow
All `/api/**` endpoints require HTTP Basic authentication.

1. Create customer: `POST /api/customers`
   `{"name":"Acme Ltd","email":"billing@acme.example"}`
2. Create plan: `POST /api/plans`
   `{"name":"API Starter","metric":"api_call","unitPrice":0.50,"freeAllowance":100,"currency":"BDT"}`
3. Subscribe: `POST /api/subscriptions`
   `{"customerId":1,"planId":1}`
4. Submit usage batch: `POST /api/usage-events`
   `[{"customerId":1,"metric":"api_call","quantity":150,"timestamp":"2026-12-08T00:00:00Z","idempotencyKey":"evt-0001"}]`
5. Generate invoice: `POST /api/billing/1`
   `{"periodKey":"2026-12","taxRate":0.05}`
6. View invoices: `GET /api/invoices/customer/1`
7. Dashboard counters: `GET /api/dashboard`

Example curl:
`curl -u admin:change-me-now -H "Content-Type: application/json" -d '{"name":"Acme Ltd","email":"billing@acme.example"}' http://localhost:8080/api/customers`

## Important scope note
This is a runnable foundation/MVP, not yet a submission-ready implementation of every requirement in the course brief. See `memory.md` for the remaining work. In particular, do not claim the course performance/accuracy targets are met until you run the required test workloads and retain the raw results.

## Public deployment
For a first demo, deploy the Dockerized app to a host that supports Docker (for example Render, Railway or a VPS) and attach a managed PostgreSQL database. Configure environment variables; never expose database ports publicly. Set a strong `METERFLOW_ADMIN_PASSWORD`, use HTTPS, and keep database backups. Free hosting tiers may sleep or have limited persistent storage. Verify current provider pricing and Java/Docker support before choosing.
