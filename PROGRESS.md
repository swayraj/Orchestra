# PROGRESS.md — Project Memory Map

**Read this file first, before PLAN.md, before anything else.** It is written so that anyone — a different person, a different machine, a different Claude session with zero prior context — can read the "Current State" section below and immediately know: what exists right now, how to prove it works, what's fragile or half-done, and what the very next action is. The day-by-day log beneath it is the detailed record of how we got here, for when the "why" behind a decision matters.

This file is updated at the end of every day, after that day's work is verified and committed. The "Current State" section is **overwritten** each time (it always reflects *now*). The dated log entries are **appended**, newest on top, and are never edited after the fact — if something changes later, a later entry says so.

---

## Current State

*(Not started yet — this section is filled in at the end of Day 1.)*

- **Last completed day:** none
- **What works right now:** nothing built yet; repo scaffold only
- **How to verify that:** n/a
- **In progress / half-done:** n/a
- **Known compromises / tech debt:** n/a
- **Immediate next step:** Day 1 — Spring Boot orchestrator skeleton + LocalStack

---

## Day-by-Day Log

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
