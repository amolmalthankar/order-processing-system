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

## Implementation Phases

### Phase 1: Core Implementation
- Finalized API contract and error shape consistency.
- Implemented concrete repository/service design.
- Implemented strict cancel semantics (cancel only from `PENDING`).
- Distinguished concurrency conflicts with `code = CONCURRENT_MODIFICATION`.
- Added defensive service-layer validation + consistent money rounding (`scale=2`).
- Fixed scheduler race behavior by incrementing `@Version` in the bulk transition query.
- Added optional pagination via `limit` (1..100).
- Wrote and verified integration tests for core flows and edge cases.
- Validated scheduler idempotency behavior.

### Phase 2: Architectural Refactoring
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

### Phase 4: Optimization & Bug Hardening
- **Resolved Cache Poisoning:** Fixed a high-severity bug where bulk scheduler updates left stale data in the Caffeine cache. Implemented manual cache eviction after bulk transitions.
- **Fixed Memory Leak:** Replaced `ConcurrentHashMap` in the Rate Limiter with a size-limited, access-expiring Caffeine cache to prevent unbounded memory growth from unique client IPs.
- **Optimized SQL Performance:** Fixed the N+1 in-memory pagination bug (HHH90003004) by removing `@EntityGraph` from paginated queries.
- **Cleaned Dev Experience:** Configured JaCoCo to exclude JDK system packages to silence instrumentation warnings on Java 21.
- **Modularized Code:** Simplified pattern sprawl while maintaining clean separation between `OrderValidator`, `PriceCalculator`, and `OrderService`.

### Phase 5: Demo Readiness, Configurability & Kafka Integration

#### Configurability Hardening
- Replaced all hardcoded magic values with `@Value`-injected properties backed by documented defaults in `application.properties`.
- Scheduler fixed-rate interval, batch size, and idempotency retention days are now all externally configurable.
- Rate limiter capacity and window duration are configurable without code changes.
- Admin password wired via `@Value` and `${ADMIN_PASSWORD}` env var in the prod profile — no credentials in source code.
- Removed conflicting `spring.cache.caffeine.spec` from properties (was silently ignored by the Java `CacheManager` bean); corrected cache `maximumSize` and `expireAfterWrite` values directly in `CacheConfig.java`.

#### N+1 Fix on List Queries
- Added `@BatchSize(size = 50)` on `Order.items` to prevent Hibernate N+1 when fetching order lists. Chosen over `JOIN FETCH` to avoid the HHH90003004 pagination-in-memory warning.

#### Kafka Integration
- Added `spring-kafka` dependency and a KRaft-mode `docker-compose.yml` (no Zookeeper).
- Introduced `OrderCreatedMessage` and `OrderStatusChangedMessage` as plain Java records — no JPA entities in the Kafka payload, no lazy-loading risk.
- `OrderKafkaPublisher` bridges existing Spring `ApplicationEvent`s to Kafka via `@EventListener` + `@Async`. `OrderService` was not modified — Kafka is a pure add-on.
- `OrderNotificationConsumer` simulates a downstream notification service consuming both topics and logging the event — demonstrates full round-trip in demo.
- All Kafka beans guarded with `@ConditionalOnProperty("spring.kafka.bootstrap-servers")` — tests require zero changes; no embedded Kafka needed.
- `@EnableAsync` added to main application class so Kafka publishing is off the HTTP thread.

#### Logging
- Configured file-based rolling logs via `application.properties` (no XML needed).
- Logs written to `logs/order-processing.log`, rolling daily and at 10MB, 30 days retention.
- `logs/` added to `.gitignore`.

#### Bruno API Collection
- Created a complete Bruno API collection (`/bruno/`) covering all endpoints across 6 folders: order lifecycle, idempotency, list/filter, cancel flow, error cases, and ops (scheduler trigger).
- Variables saved between requests via `script:post-response` blocks (e.g. `orderId`, `cancelOrderId`).
- Hardcoded query params directly in URL strings to work around Bruno's `params:query` block not appending to URL correctly.

## Verification Performed

- Ran complete automated tests (`./mvnw test`)
- Verified all required PRD features:
  - create, get, list/filter, update status, cancel
  - scheduler move pending to processing
  - 400/404/409 behavior
- Conducted full End-to-End (E2E) verification of idempotency, security, and versioning.
- Verified Kafka end-to-end in live demo: order created → published to Kafka (32ms) → consumed by notification listener (6ms) — all off the HTTP thread.
- Verified scheduler running on correct 5-minute fixed-rate interval via log timestamps.

## Ownership Statement

AI accelerated drafting and boilerplate, but business rules, architectural patterns, edge-case handling, and final implementation correctness were manually verified and finalized through multiple iterative audit cycles.
