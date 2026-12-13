# Orchestra

A real-time order processing engine built around the **SAGA pattern** — a central orchestrator coordinates distributed transactions across independent Payment, Inventory, and Fulfillment microservices, with automatic compensation (rollback) on failure, a DynamoDB transaction ledger as the source of truth, circuit breakers, and self-healing infrastructure.

> 🚧 **Work in progress.** This is a 10-day build sprint. Currently on **Day 1 of 10** — see [PLAN.md](PLAN.md) for the full roadmap and [PROGRESS.md](PROGRESS.md) for a detailed day-by-day log of what's built, what's stubbed, and what's next.

## What this is

Instead of a traditional 2-phase-commit distributed transaction, this system uses the **SAGA pattern**: each service does its own work independently, and if a later step fails, the orchestrator runs compensating actions (refund a payment, restore inventory, cancel a shipment) to undo what already succeeded — the same approach used by companies like Netflix, Uber, and Stripe for order/payment flows.

```
Client -> API Gateway -> SAGA Orchestrator -> SQS (order queue)
                              |
                              +-- DynamoDB (transaction ledger)
                              |
                              +-- Payment Service    (charge / refund)
                              +-- Inventory Service  (reserve / restore)
                              +-- Fulfillment Service (ship / cancel)
```

## Current status (Day 1)

- ✅ Orchestrator service boots (Spring Boot 4.2.0, Java 21)
- ✅ `SagaOrchestrator` runs a 3-step `CompletableFuture` chain (payment → inventory → fulfillment), each step stubbed and each queuing its own compensation action on success
- ✅ LocalStack running locally with DynamoDB/SQS/SNS available
- ⬜ Real HTTP calls to Payment/Inventory/Fulfillment services (not built yet — Days 3-4)
- ⬜ DynamoDB-backed transaction ledger + idempotency (Day 2)
- ⬜ Terraform infra, compensation execution, circuit breakers, load testing (Days 5-10)

See [PROGRESS.md](PROGRESS.md)'s "Current State" section for the authoritative, always-current picture of what works right now.

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2.0 |
| Message Queue | AWS SQS (FIFO) |
| Notifications | AWS SNS |
| State Store | AWS DynamoDB |
| Transaction Log | PostgreSQL 16 |
| Container | Docker + ECS Fargate |
| IaC | Terraform |
| Observability | CloudWatch + X-Ray |
| Testing | JUnit 5 + Testcontainers |
| Local Dev | LocalStack |

## Project structure

```
Orchestra/
├── orchestrator/          # SAGA orchestrator (Spring Boot) — the only service that talks to AWS
├── payment-service/        # Payment microservice (not yet built)
├── inventory-service/       # Inventory microservice (not yet built)
├── fulfillment-service/      # Fulfillment microservice (not yet built)
├── terraform/             # IaC — modules + environments (not yet built)
├── docker-compose.yml       # LocalStack (DynamoDB/SQS/SNS) for local dev
├── PLAN.md                # 10-day roadmap
└── PROGRESS.md              # Day-by-day build log — the project's memory map
```

## Running it locally

**Prerequisites:** Java 21, Docker, a [LocalStack](https://www.localstack.cloud/) account + auth token (free tier works).

1. Create a `.env` file at the repo root (see `.env.example`) with your `LOCALSTACK_AUTH_TOKEN`.
2. Start LocalStack:
   ```
   docker-compose up -d
   ```
3. Run the orchestrator:
   ```
   cd orchestrator
   ./mvnw spring-boot:run
   ```
4. Check it's up:
   ```
   curl http://localhost:8080/actuator/health
   ```

## Running tests

```
cd orchestrator
./mvnw test
```
