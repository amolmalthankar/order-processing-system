# Order Processing System (Take-Home)

Backend service for creating and managing e-commerce orders with a strict lifecycle and scheduled state progression.

## Tech Stack

- Java 21 (LTS) with virtual threads (`spring.threads.virtual.enabled=true`)
- Spring Boot 3, Spring Web, Spring Data JPA, Spring Validation
- Spring Security (Basic Auth for internal jobs)
- H2 in-memory database (production-ready for Postgres/MySQL via Flyway)
- Caffeine Cache-aside & ShedLock Distributed Locking
- Bucket4j per-IP Rate Limiting
- Apache Kafka (KRaft mode, via Docker) for domain event streaming
- JUnit 5 + Spring Boot Test + MockMvc
- JaCoCo (Coverage reporting)
- Logback rolling file logs

## Architectural Decisions

While a simpler implementation was possible, I chose to implement industry-standard design patterns to demonstrate how the system would scale in a production environment. This ensures the codebase remains maintainable, follows the SOLID principles, and allows for new business rules to be added without modifying existing core logic.

### Implemented Patterns & Features

- **State Pattern**: Encapsulates order lifecycle rules within the `OrderStatus` enum, removing complex conditional logic from the service layer.
- **Domain Events (Observer)**: Decouples the core ordering logic from side-effects via Spring `ApplicationEvent`s. A separate `OrderKafkaPublisher` bridges these events to Kafka topics without touching `OrderService`.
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

Kafka is optional but recommended to see the full event streaming demo.

**With Kafka (full demo):**
```bash
# 1. Start Kafka (KRaft mode, no Zookeeper)
docker compose up -d

# 2. Start the application
./mvnw spring-boot:run
```

**Without Kafka:**
```bash
# Remove or comment out spring.kafka.bootstrap-servers in application.properties
./mvnw spring-boot:run
```

Application logs are written to `logs/order-processing.log` (rolling daily, 30-day retention).

## Run Tests & Coverage

```bash
./mvnw test
```
Tests run without Kafka — no embedded broker needed. The JaCoCo coverage report is generated at `target/site/jacoco/index.html`. Current coverage: **~95%**.

## Kafka Event Streaming

Two topics are auto-created on startup:

| Topic | Published when |
|---|---|
| `order.created` | A new order is successfully created |
| `order.status-changed` | An order transitions to any new status |

The `OrderKafkaPublisher` listens to Spring domain events and forwards them to Kafka **asynchronously** (off the HTTP thread). An `OrderNotificationConsumer` simulates a downstream notification service consuming both topics — in production this would be a separate microservice.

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

```
PENDING ──► PROCESSING ──► SHIPPED ──► DELIVERED
   │
   └──────────────────────────────────► CANCELLED
```

| Transition | Trigger |
|---|---|
| `PENDING → PROCESSING` | Automated scheduler (every 5 min) or manual job trigger |
| `PROCESSING → SHIPPED` | Manual status update |
| `SHIPPED → DELIVERED` | Manual status update |
| `PENDING → CANCELLED` | DELETE endpoint |

`DELIVERED` and `CANCELLED` are terminal states. No skipped or backward transitions are allowed.

## AI Usage

See `AI_USAGE.md` for AI assistance details, issues found, and manual corrections.
