# PLAN.md — Real-Time Order Processing Engine (SAGA Orchestrator)

## Goal

Build a production-grade distributed order processing system using the SAGA pattern. A SAGA orchestrator (Spring Boot) coordinates three independent microservices — Payment, Inventory, Fulfillment — over SQS, with a DynamoDB transaction ledger as the source of truth, automatic compensation on failure, circuit breakers, CloudWatch self-healing, and full local emulation via LocalStack. Deployed with Terraform. Real AWS deploy is an optional stretch goal (Day 10) — the sprint is built and demoed entirely on LocalStack.

## Capacity

10 days, solo (user + Claude), teach-and-paste workflow (see [CLAUDE.md](CLAUDE.md)).

## Architecture — Tech Stack

| Layer | Technology | Why |
|---|---|---|
| Language | Java 21 | Strong concurrency primitives |
| Framework | Spring Boot 3.3 | Production-ready, battle-tested |
| HTTP Client | Spring WebClient | Async, built-in |
| Message Queue | AWS SQS (FIFO) | Reliable delivery, ordering |
| Notifications | AWS SNS | Push to client/ops |
| State Store | AWS DynamoDB | Transaction ledger, source of truth |
| Transaction Log | PostgreSQL 16 | Per-service ACID storage (charges/reserves/shipments) |
| Container | Docker + ECS Fargate | Serverless containers |
| IaC | Terraform | Reproducible infra, LocalStack + real AWS |
| Observability | CloudWatch + X-Ray | Metrics, logs, tracing |
| Testing | JUnit 5 + Testcontainers | Local Postgres/DynamoDB/LocalStack in tests |
| Local Dev | LocalStack | Emulates SQS/SNS/DynamoDB/RDS locally |

## Success Criteria

- Handle 1000+ orders/min at <100ms p99 latency (measured via JMeter)
- Zero data loss — DynamoDB transaction ledger is source of truth
- Automatic compensation on payment/inventory/fulfillment failure
- Self-healing via CloudWatch alarms + Lambda (orchestrator crash / high failure rate)
- End-to-end Terraform deployment to ECS Fargate (LocalStack; real AWS optional)

## Roadmap

| Day | Goal | Status |
|---|---|---|
| 1 | SAGA orchestrator skeleton: Spring Boot project, LocalStack Docker, `SagaOrchestrator` with CompletableFuture chain shape, `SagaTransaction` model | ⬜ Pending |
| 2 | Transaction ledger (DynamoDB table + client), idempotency dedup (ConcurrentHashMap), unit tests (Testcontainers DynamoDB local) | ⬜ Pending |
| 3 | Payment + Inventory microservices: REST endpoints (`/charge`, `/refund`, `/reserve`, `/restore`), PostgreSQL persistence | ⬜ Pending |
| 4 | Fulfillment microservice (`/ship`, `/cancel`) + circuit breaker wiring on orchestrator calls, integration tests (mocked services, full saga flow) | ⬜ Pending |
| 5 | Terraform modules: ecs/, rds/, dynamodb/, sqs/, sns/; LocalStack docker-compose; deploy locally, verify full flow | ⬜ Pending |
| 6 | SQS FIFO queue replacing direct calls, auto-scaling trigger on queue depth, verify async ingestion end-to-end | ⬜ Pending |
| 7 | Compensation logic (refund/restore/cancel in reverse order) + exponential backoff/retry strategy per service | ⬜ Pending |
| 8 | CloudWatch alarms (HighFailureRate, OrchestratorCrashed) + Lambda self-heal, X-Ray tracing, chaos test (kill pod mid-saga, verify resume) | ⬜ Pending |
| 9 | Load testing (JMeter, 1000 orders/min / 10 min, measure p50/p95/p99), fix bottlenecks found | ⬜ Pending |
| 10 | README + runbook, Grafana/CloudWatch dashboard, demo recording; optional real-AWS deploy if time allows | ⬜ Pending |

## Reference

Full HLD/LLD, SAGA flow, concurrency code patterns, DB schema, resilience design, and interview Q&A are in [Project_to_implement.pdf](Project_to_implement.pdf) — read that for the "why" behind any given day's design before building it.
