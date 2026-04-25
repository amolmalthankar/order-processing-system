# AI Usage Report

## Tools Used

- Cursor AI assistant
- ChatGPT for PRD refinement and checklisting

## What AI Was Used For

- Drafting and refining PRD versions
- Producing endpoint and test strategy checklists
- Generating implementation scaffolding for controllers/services/tests
- Reviewing state machine and transition constraints

## Issues Found in AI-Generated Drafts

1. Some drafts suggested physical delete semantics for cancel.
   - Corrected to state transition (`PENDING -> CANCELLED`) only.
2. Some drafts were too loose on transition enforcement.
   - Added strict transition matrix and centralized validation.
3. Early suggestions under-specified scheduler race safety.
   - Implemented guarded update with `WHERE status = 'PENDING'`.

## Manual Corrections and Decisions

- Finalized API contract and error shape consistency
- Implemented concrete repository/service design
- Implemented strict cancel semantics (cancel only from `PENDING`)
- Distinguished concurrency conflicts with `code = CONCURRENT_MODIFICATION`
- Added defensive service-layer validation + consistent money rounding (`scale=2`)
- Fixed scheduler race behavior by incrementing `@Version` in the bulk transition query
- Added optional pagination via `limit` (1..100)
- Wrote and verified integration tests for core flows and edge cases
- Validated scheduler idempotency behavior

### Phase 2: Architectural Refactoring (Manual Direction)
- Manually directed the refactoring from a CRUD-style service into a pattern-oriented architecture.
- Replaced static transition maps with the **State Pattern** inside the enum for better encapsulation.
- Extracted **Strategy Pattern** for pricing to separate calculation from orchestration.
- Implemented **Chain of Responsibility** for validation to ensure the system follows the Open-Closed principle.
- Introduced **Domain Events** (Observer) to decouple side-effects from core business logic.
- Configured **Caffeine Cache-aside** for performance optimization.
- Enhanced **Rate Limiting** to be per-client IP using a Decorator-like approach.

### Phase 3: Production Readiness & Hardening
- Secured internal job triggers using **Spring Security** with role-based access control.
- Implemented per-client rate limiting with standard-compliant `Retry-After` headers and consistent error responses.
- Added critical **database indices** for idempotency cleanup and customer-based queries.
- Enforced strict **data integrity** with length constraints on all key fields in DB and DTOs.
- Integrated **Flyway** for reliable schema management.
- Enabled **distributed locking** via ShedLock to ensure scheduler safety in clustered environments.
- Exposed **health and metrics** via Spring Boot Actuator for cloud observability.
- Refactored `listOrders` to support a dedicated `OrderStatusFilter` with an `ALL` option.

### Phase 4: Optimization & Bug Hardening (Final Audit)
- **Resolved Cache Poisoning:** Fixed a high-severity bug where bulk scheduler updates left stale data in the Caffeine cache. Implemented manual cache eviction after bulk transitions.
- **Fixed Memory Leak:** Replaced `ConcurrentHashMap` in the Rate Limiter with a size-limited, access-expiring Caffeine cache to prevent unbounded memory growth from unique client IPs.
- **Optimized SQL Performance:** Fixed the "N+1 in-memory pagination" bug (HHH90003004) by removing `@EntityGraph` from paginated queries.
- **Cleaned Dev Experience:** Configured JaCoCo to exclude JDK system packages to silence instrumentation warnings on modern Java 21 environments.
- **Modularized Code:** Simplified pattern sprawl while maintaining clean separation between `OrderValidator`, `PriceCalculator`, and `OrderService`.

## Verification Performed

- Ran complete automated tests (`./mvnw test`)
- Verified all required PRD features:
  - create, get, list/filter, update status, cancel
  - scheduler move pending to processing
  - 400/404/409 behavior
- Conducted full End-to-End (E2E) verification of idempotency, security, and versioning.

## Ownership Statement

AI accelerated drafting and boilerplate, but business rules, architectural patterns, edge-case handling, and final implementation correctness were manually verified and finalized through multiple iterative audit cycles.
