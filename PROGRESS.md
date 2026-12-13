# PROGRESS.md — Project Memory Map

**Read this file first, before PLAN.md, before anything else.** It is written so that anyone — a different person, a different machine, a different Claude session with zero prior context — can read the "Current State" section below and immediately know: what exists right now, how to prove it works, what's fragile or half-done, and what the very next action is. The day-by-day log beneath it is the detailed record of how we got here, for when the "why" behind a decision matters.

This file is updated at the end of every day, after that day's work is verified and committed. The "Current State" section is **overwritten** each time (it always reflects *now*). The dated log entries are **appended**, newest on top, and are never edited after the fact — if something changes later, a later entry says so.

---

## Current State

- **Last completed day:** Day 1
- **Repo:** [github.com/swayraj/Orchestra](https://github.com/swayraj/Orchestra) (public). Remote `origin` is set up and everything committed locally as of this entry has been pushed to `main` — run `git status` to confirm nothing's been committed locally since without pushing.
- **What works right now:**
  - `orchestrator/` is a running Spring Boot 4.2.0 (Java 21) app — boots cleanly, `/actuator/health` returns `{"status":"UP"}`.
  - `SagaOrchestrator.executeSaga()` runs a full 3-step `CompletableFuture` chain (payment → inventory → fulfillment, all stubbed) and returns a `SagaTransaction` marked `COMPLETED`, with all 3 steps recorded and 3 compensation actions queued.
  - LocalStack is running in Docker with DynamoDB, SQS, and SNS available (auth-token gated — token lives in a local `.env`, not committed).
- **How to verify that:**
  ```
  cd orchestrator
  .\mvnw.cmd test
  ```
  Expect `Tests run: 2, Failures: 0, Errors: 0`, `BUILD SUCCESS`.
  ```
  docker ps
  ```
  Expect `orchestra-localstack-1` with status `Up ... (healthy)`.
- **In progress / half-done:** nothing — Day 1 is fully closed out.
- **Known compromises / tech debt:**
  - `ExecutorConfig`'s thread pool is a plain `Executors.newFixedThreadPool(10)`, not the PDF's bounded-queue/backpressure design — real sizing deferred to Day 9 (load testing).
  - All three saga steps (`chargePayment`/`reserveInventory`/`createShipment`) are hardcoded stubs — no real HTTP calls, no real services exist yet (Days 3-4).
  - `SagaTransaction` exists only in memory for the duration of one `executeSaga()` call — no persistence, no idempotency guard yet (Day 2).
  - Resilience4j's Spring Boot 4 compatibility is unverified — a watch item for Day 7 (circuit breaker), not yet a confirmed problem.
- **Immediate next step:** Day 2 — DynamoDB-backed transaction ledger (`TransactionManager`) + idempotency deduplication (`ConcurrentHashMap`), replacing the in-memory-only transaction.
- **Handoff notes for whoever starts Day 2** (don't re-derive these — they're already decided):
  - Run the Day 1 Health Check first (`.\mvnw.cmd test` + `docker ps`), per CLAUDE.md, before writing any Day 2 code.
  - Put the new persistence code in a new `com.orchestra.saga.repository` package (e.g. `TransactionRepository`). Keep `SagaOrchestrator` focused on orchestration only — it should call the repository, not contain DynamoDB logic itself.
  - `SagaTransaction` already has a `version` field and a copy constructor built specifically for the optimistic-locking update pattern (see the PDF, page 7: build a modified copy, bump its version, write with a condition that fails if the stored version has moved). Use that existing shape — it wasn't an accident.
  - DynamoDB client must point at LocalStack, not real AWS: `endpointOverride(URI.create("http://localhost:4566"))`, a region (e.g. `us-east-1`), and a static/dummy `AwsBasicCredentials` — LocalStack doesn't validate the credential values, but the AWS SDK requires something non-empty.
  - Table schema is already specified (PDF page 8) — don't redesign it: PK `transactionId`, SK `createdAt`, attributes `status`/`steps`/`version`/`ttl` (7-day auto-cleanup), GSI `status-index` (for querying all PENDING transactions).
  - Idempotency dedup is a **separate, additional** layer from the DynamoDB ledger — an in-memory `ConcurrentHashMap<String, IdempotencyResult>` with `putIfAbsent`, used as a fast duplicate-request check. It doesn't replace DynamoDB as the source of truth; both exist together.
  - Stay scoped to Day 2 only. Specifically do **not**: touch `ExecutorConfig`'s thread pool sizing (that's Day 9, needs real load-test data first), or start wiring real HTTP calls to Payment/Inventory/Fulfillment (that's Days 3-4) — even though having real persistence might make that feel like the natural next thing to do.

---

## Day-by-Day Log

## Day 1 — SAGA orchestrator skeleton: Spring Boot project, LocalStack Docker, SagaOrchestrator with CompletableFuture chain shape, SagaTransaction model
Commit: `311e551` · Date: 2026-12-13/14

**Built:**
- `orchestrator/` — standalone Spring Boot 4.2.0 project (Java 21), generated via Spring Initializr (Spring Web + Actuator), group `com.orchestra`, artifact `orchestrator`, base package `com.orchestra.saga`.
- `pom.xml` — added `software.amazon.awssdk:bom:2.29.26` (import scope, in `<dependencyManagement>`) plus `dynamodb`, `sqs`, `sns` dependencies (no explicit versions — inherited from the BOM).
- `docker-compose.yml` (repo root) — single `localstack` service, port 4566, `SERVICES=dynamodb,sqs,sns`, auth token wired via `${LOCALSTACK_AUTH_TOKEN}`.
- `.env` (repo root, gitignored) — holds the real `LOCALSTACK_AUTH_TOKEN`. `.env.example` (committed) documents the variable name only.
- `com/orchestra/saga/model/` — `SagaTransaction.java` (transactionId, status, createdAt, steps map, toCompensate list, version counter, plus a copy constructor for future optimistic-locking updates), `TransactionStatus.java` (PENDING/COMPENSATING/COMPLETED/FAILED enum), `StepResult.java` (success/failure outcome with static factory methods), `CompensationAction.java` (stepName + description pair).
- `com/orchestra/saga/config/ExecutorConfig.java` — `@Bean ExecutorService sagaExecutor()`, a fixed pool of 10 threads.
- `com/orchestra/saga/SagaOrchestrator.java` — `executeSaga()` builds a new `SagaTransaction`, chains `chargePayment` → `reserveInventory` → `createShipment` via `CompletableFuture.supplyAsync`/`.thenCompose`, then `.handle(...)` sets final status to `COMPLETED` or `FAILED`. Each stubbed step records itself in `steps` and queues its own compensation action.
- `src/test/java/com/orchestra/saga/SagaOrchestratorTest.java` — one test, instantiates `SagaOrchestrator` directly (no Spring context), calls `executeSaga().get()`, asserts `COMPLETED` status, all 3 steps present, 3 compensation actions queued.
- `application.properties` — `spring.application.name=orchestrator`, `spring.main.banner-mode=off`.

**Decisions made (and why):**
- **Spring Boot 4.2.0 instead of the PDF's 3.3** — 3.3 is no longer a sane Initializr default by Dec 2026; no part of the SAGA/concurrency design depends on the Spring Boot version, and staying current matters for a portfolio piece. Noted risk: Resilience4j's Spring Boot integration may lag behind a brand-new major version — flagged to check specifically on Day 7, with a fallback plan (wire the plain `resilience4j-circuitbreaker` core library by hand if the Spring Boot 4 starter isn't ready).
- **No shared parent POM across the four services** — each service's `pom.xml` stays fully self-contained; more repetition, zero coupling between independently-deployed services.
- **Package base `com.orchestra.saga`** instead of the PDF's placeholder `com.swaraj.saga` — matches the project's actual name, "Orchestra".
- **`CLAUDE.md` and the two source design docs (PDF/docx) excluded from GitHub** via `.gitignore`, per explicit user request — kept local-only, folded into this same Day 1 commit (amended) rather than added as a separate commit, since nothing had been pushed to a remote yet.
- **`ExecutorConfig` uses a plain `Executors.newFixedThreadPool(10)` today**, not yet the PDF's bounded `ThreadPoolExecutor` + `LinkedBlockingQueue` + `CallerRunsPolicy` backpressure design — deferred until Day 9's load test gives real numbers to size against, rather than guessing now.
- **`executeSaga()` takes no parameters** — there's no real `Order` request DTO yet (that arrives once Day 2+ needs a real API shape); today's version always runs the same hardcoded stub chain, just to prove the wiring.
- **`SagaOrchestratorTest` builds the orchestrator via `new`, not `@SpringBootTest`** — a true unit test per our testing conventions (fast, no Spring context); a plain `ExecutorService` is all it needs.

**What took time / was harder than expected:**
- Spring Initializr's downloaded zip, once extracted, landed one folder too deep (`orchestrator/orchestrator/...`) — a Windows "Extract All" quirk that wraps contents in a folder named after the zip when extracting into an existing folder. Had to flatten it manually (`mv orchestrator/* .` + remove the empty nested folder).
- A `pom.xml` edit instruction ("add this block right after `</properties>`") was ambiguous and got pasted right after the *opening* `<properties>` tag instead — nested `<dependencyManagement>` inside `<properties>`, which Maven's XML parser rejects (a `<properties>` element can only contain simple text children, not further nested elements). Took a full file read to spot exactly where the structure broke, since the error message only gave a line/column, not the semantic cause.
- LocalStack failed silently on the first `docker-compose up -d` — `docker ps` showed nothing running even though Compose reported the container as started. The real cause only surfaced via `docker logs`: LocalStack's current image (as of their 2026.3.0 release) merged the Community and Pro images into one, and now requires a valid `LOCALSTACK_AUTH_TOKEN` even to run the free-tier services (DynamoDB/SQS/SNS) — it exits with code 55 ("License activation failed") without one. This is a licensing change that postdates the original PDF design doc, so it wasn't something the plan anticipated.

**Compromises / shortcuts / tech debt:**
- Thread pool sizing is a placeholder (`newFixedThreadPool(10)`), not the production backpressure design from the PDF. Real fix: `ThreadPoolExecutor` with a bounded `LinkedBlockingQueue` and `CallerRunsPolicy`, sized via the `2×cores`/`4×cores` formula — planned for Day 9 once load testing shows what's actually needed.
- All three saga steps are hardcoded stubs (`StepResult.success("stub: ...")`) — no real HTTP calls, no real Payment/Inventory/Fulfillment services exist yet. Real fix: Days 3-4 replace each stub with a `WebClient` call to the corresponding microservice.
- `SagaTransaction` is not persisted anywhere — it exists only in memory for the lifetime of one `executeSaga()` call, and is lost the moment that call returns. Real fix: Day 2 adds a DynamoDB-backed `TransactionManager`.
- No idempotency deduplication yet (the `ConcurrentHashMap`-based guard from the design doc). Real fix: also Day 2.
- Resilience4j + Spring Boot 4 compatibility is unverified, not yet a confirmed problem — just an open question for Day 7.

**Bugs found and fixed:**
- **Symptom:** `mvnw.cmd dependency:resolve` failed with `Non-parseable POM ... TEXT must be immediately followed by END_TAG` at line 31, column 27. **Root cause:** the AWS SDK BOM's `<dependencyManagement>` block had been nested inside `<properties>` instead of being its own sibling element — `<properties>` can only validly contain simple text elements (like `<java.version>21</java.version>`), not further nested complex elements. **Fix:** moved the `<dependencyManagement>` block to sit as its own top-level element, after `</properties>` closes.
- **Symptom:** Spring Initializr's generated files ended up at `orchestrator/orchestrator/src/...` instead of `orchestrator/src/...`. **Root cause:** Windows "Extract All" wraps a zip's contents in a folder named after the zip when extracting into a folder that already exists. **Fix:** moved all contents up one level, removed the now-empty nested folder.
- **Symptom:** `docker-compose up -d` reported the container as "Started," but `docker ps` showed an empty table (nothing running). **Root cause** (found via `docker logs orchestra-localstack-1`): LocalStack's current image requires a valid `LOCALSTACK_AUTH_TOKEN` and exits with code 55 ("License activation failed") without one. **Fix:** created a LocalStack account, generated an auth token, stored it in a new gitignored `.env` file, referenced it in `docker-compose.yml` via `${LOCALSTACK_AUTH_TOKEN}`, and added a committed `.env.example` placeholder so this requirement is documented for anyone else setting the project up.

**Left unfinished / explicitly out of scope for today:**
- No REST endpoint to trigger `executeSaga()` over HTTP — today's verification is a JUnit test calling the orchestrator directly in-process. An HTTP-triggered order endpoint wasn't part of Day 1's goal; it'll make more sense once Day 2 adds a real transaction ledger and request shape.
- No DynamoDB table or any actual AWS resource creation yet — LocalStack is running and reachable, but nothing has been provisioned against it.
- Terraform directories (`terraform/modules/`, `terraform/environments/`) are still just placeholder `.gitkeep` files — no actual Terraform code (that's Days 5-6).

**How to verify this day's work still works (for tomorrow's health check):**
```
cd orchestrator
.\mvnw.cmd test
```
Expect: `Tests run: 2, Failures: 0, Errors: 0`, `BUILD SUCCESS`.
```
docker ps
```
Expect: `orchestra-localstack-1` with status `Up ... (healthy)`.
Optional full-boot check:
```
.\mvnw.cmd spring-boot:run
curl http://localhost:8080/actuator/health
```
Expect: `{"status":"UP"}`.

**Next step:** Day 2 — build the DynamoDB-backed transaction ledger (`TransactionManager`) and idempotency deduplication (`ConcurrentHashMap`), replacing the in-memory-only `SagaTransaction` with real persistence.

<!--
Template for each entry below. Fill in every section — a blank "Compromises" or
"What took time" is a claim that nothing was hard or cut, which is rarely true.
Be specific: name files, endpoints, class names, exact commands, exact error
messages. A reader should never have to guess or re-derive something you
already figured out.

## Day N — [Goal from PLAN.md]
Commit: `<hash>` · Date: YYYY-MM-DD

**Built:**
- Specific, concrete list: files/classes/endpoints added or changed, and what they do.
  Not "added pagination" — "added `page`/`size` query params to GET /orders,
  new `PaginationResponse` DTO in dto/, offset calculated in OrderService.getOrders()".

**Decisions made (and why):**
- Any choice where another option existed. State the option taken, the option
  passed over, and the reason — so it isn't re-litigated or second-guessed later
  without knowing why it was settled this way.

**What took time / was harder than expected:**
- Be honest here. "Spent 2 hours on X because Y" is exactly what a cold reader
  needs so they don't walk into the same wall, or so they know a given piece
  is more fragile than it looks.

**Compromises / shortcuts / tech debt:**
- Anything done the quick way instead of the right way, anything stubbed out,
  anything deferred to a later day or marked optional. State what was skipped
  and what the "real" fix would be, so it's a deliberate tracked decision, not
  a silently forgotten one.

**Bugs found and fixed:**
- Symptom → root cause → fix. Future-proofs against the same class of bug.

**Left unfinished / explicitly out of scope for today:**
- What this day's goal implied but we did NOT do, and why (ran out of time,
  belongs to a later day, descoped). This is different from "compromises" —
  this is work not started at all, not work done imperfectly.

**How to verify this day's work still works (for tomorrow's health check):**
- Exact commands. e.g.:
  ```
  cd orchestrator && ./mvnw spring-boot:run
  curl http://localhost:8080/actuator/health
  ```
- Expected output/result.

**Next step:** one sentence — what Day N+1 picks up.

-->
