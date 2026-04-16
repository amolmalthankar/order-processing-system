# Product Requirements Document (PRD) - Order Processing System

## 1. Overview
The Order Processing System is a production-grade backend service designed to manage the lifecycle of e-commerce orders. It prioritizes reliability, security, and scalability through advanced architectural patterns such as deterministic idempotency, state-machine-based transitions, and per-client rate limiting.

## 2. Core Features
### 2.1 Order Creation
- **Multiple Items:** Customers can place orders containing one or more items.
- **Advanced Validation:** Implements a **Chain of Responsibility** pipeline (Customer -> Items -> Pricing) to ensure the system is extensible and follows the Open-Closed principle.
- **Deterministic Idempotency:** Support for `Idempotency-Key` header using Type-3 UUIDs to prevent duplicate orders across network retries.

### 2.2 Order Retrieval & Listing
- **Lookup by ID:** Efficient fetching of order details, optimized with **Caffeine caching**.
- **Filtered Listing:** List orders using a dedicated `OrderStatusFilter` (supporting specific statuses or `ALL`) and pagination (`limit` parameter).
- **Performance Optimized:** Uses database-level pagination for large datasets, avoiding in-memory fetch overhead (prevents HHH90003004).
- **Optimized Data Fetching:** Uses Entity Graphs to solve the N+1 problem for single-order lookups.

### 2.3 Order Lifecycle Management
- **State Machine:** Orders follow a strict lifecycle (`PENDING -> PROCESSING -> SHIPPED -> DELIVERED`) enforced directly within the `OrderStatus` enum (State Pattern).
- **Cancellation:** Orders can only be cancelled if they are in the `PENDING` status.
- **Concurrency Control:** Optimistic locking via JPA `@Version` to handle race conditions, with version tracking exposed in the API.

### 2.4 Automated Background Processing
- **State Progression:** A background job automatically transitions `PENDING` orders to `PROCESSING` every 5 minutes.
- **Cache Integrity:** Fixed **Cache Poisoning** issues by ensuring bulk scheduler updates trigger a full eviction of the Caffeine second-level cache.
- **Distributed Locking:** Uses **ShedLock** to ensure only one instance of the job runs in a clustered environment.
- **Data Cleanup:** Automatic pruning of old idempotency records to prevent table bloat.

## 3. Technical Constraints & Security
### 3.1 Data Integrity
- **Field Constraints:** `customerId` and `productId` are limited to 128 characters in both DTOs and DB.
- **Precision Pricing:** All monetary calculations use `BigDecimal` with half-up rounding to 2 decimal places, centralized in a `PriceCalculator`.
- **Schema Migrations:** Managed via **Flyway** for reliable and versioned database updates.

### 3.2 Security
- **Internal Protection:** Internal job triggers (`/internal/jobs/**`) are secured with Spring Security (HTTP Basic) and restricted to the `INTERNAL` role.
- **Rate Limiting:** Per-client (IP-based) rate limiting using the **Token Bucket** algorithm (100 req/min) with a memory-safe Caffeine storage backend and standard `Retry-After` headers.

### 3.3 Observability
- **Health & Metrics:** Integrated **Spring Boot Actuator** exposing `/actuator/health` and `/actuator/metrics` (including recorded cache statistics).
- **Request Tracing:** Correlation IDs injected into logs and headers via a custom filter for end-to-end traceability.
- **Documentation:** API exploration via **Swagger UI** (`/swagger-ui/index.html`). Internal endpoints are hidden for security.

## 4. Architecture Design Patterns
- **State Pattern:** Lifecycle rules and transitions encapsulated within the `OrderStatus` enum.
- **Chain of Responsibility:** Validation logic decoupled into a pipeline of specialized validators.
- **Domain Events:** Decoupled side-effects using `OrderCreatedEvent` and `OrderStatusChangedEvent`.
- **Cache-aside:** Performance-optimized read paths using selective and bulk Cache Eviction.
- **Strategy Pattern:** (Embedded) Modular pricing logic prepared for multi-strategy extensions.
