# Order Processing System (Take-Home)

Backend service for creating and managing e-commerce orders with a strict lifecycle and scheduled state progression.

## Tech Stack

- Java 21+ (LTS) with Spring Boot 3
- Spring Web, Spring Data JPA, Spring Validation
- Spring Security (Basic Auth for internal jobs)
- H2 in-memory database (Production ready for Postgres/MySQL via Flyway)
- Caffeine Caching & ShedLock Distributed Locking
- JUnit 5 + Spring Boot Test + MockMvc
- JaCoCo (Coverage reporting)

## Architectural Decisions

While a simpler implementation was possible, I chose to implement industry-standard design patterns to demonstrate how the system would scale in a production environment. This ensures the codebase remains maintainable, follows the SOLID principles, and allows for new business rules to be added without modifying existing core logic.

### Implemented Patterns & Features

- **State Pattern**: Encapulates order lifecycle rules within the `OrderStatus` enum, removing complex conditional logic from the service layer.
- **Domain Events (Observer)**: Decouples the core ordering logic from side-effects (logging, external updates) via Spring ApplicationEvents.
- **Strategy Pattern (Merged into Calculator)**: Centralized pricing logic for easy extension.
- **Chain of Responsibility (Merged into Validator)**: Streamlined validation pipeline.
- **Decorator-style Rate Limiting**: Enhances security by maintaining individual buckets for each client IP.
- **Cache-aside**: Optimized hot read paths using Caffeine caching with selective eviction and bulk invalidation.
- **Deterministic Idempotency**: Uses deterministic UUIDs based on the idempotency key for robust duplicate prevention.

## Operation & Observability

### Access Endpoints
- **Application**: `http://localhost:8080`
- **Swagger UI**: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- **Health Check**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- **Metrics**: [http://localhost:8080/actuator/metrics](http://localhost:8080/actuator/metrics)
- **H2 Console**: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:orders`)

### Security Credentials
Internal endpoints and Actuator admin paths require Basic Authentication:
- **Username**: `admin`
- **Password**: `admin123`

## Run Locally

```bash
./mvnw spring-boot:run
```

## Run Tests & Coverage

```bash
./mvnw test
```
The JaCoCo coverage report will be generated at: `target/site/jacoco/index.html`. Current coverage: **~95%**.

## API Endpoints

Base path: `/api/v1/orders`

- `POST /api/v1/orders` - create order
- `GET /api/v1/orders/{id}` - get order by id
- `GET /api/v1/orders` - list orders (default page size: 10)
- `GET /api/v1/orders?status=ALL` - explicit alias for "all statuses"
- `GET /api/v1/orders?status=PENDING` - list/filter orders by status
- Optional query param: `limit` (1..100) to cap the number of returned orders
- `PATCH /api/v1/orders/{id}/status` - manual status transition
- `DELETE /api/v1/orders/{id}` - cancel order (`PENDING` only)

Internal endpoints (Secured):
- `POST /internal/jobs/pending-to-processing` - Trigger scheduler manually

Optional header:
- `Idempotency-Key` (if provided, retries will return the same created order)

## Order Lifecycle

Allowed transitions:
- `PENDING -> PROCESSING`
- `PROCESSING -> SHIPPED`
- `SHIPPED -> DELIVERED`
- `PENDING -> CANCELLED`

Rules:
- No skipped transitions
- No backward transitions
- `DELIVERED` and `CANCELLED` are terminal states

## AI Usage

See `AI_USAGE.md` for AI assistance details, issues found, and manual corrections.
