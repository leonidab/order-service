# Order Service

Spring Boot 4.0 / Java 25 service for order placement and product catalog.

---

## Setup & Running

**Prerequisites:** Java 25+

```bash
# Run
./mvnw spring-boot:run

# Run tests
./mvnw test

# Build fat jar
./mvnw package
java -jar target/order-service-0.0.1-SNAPSHOT.jar
```

The service starts on `http://localhost:8080`.  
H2 console available at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:testdb`).

---

## Design & Architecture

### Hexagonal (Ports & Adapters)

The service is split into two bounded contexts — ordering and catalog — each structured in four layers:

```
api/          ← inbound adapters (REST controllers, DTOs)
application/  ← use cases (port.in interfaces + services) and outgoing ports (port.out interfaces)
domain/       ← pure domain model, value objects, domain events — zero framework dependencies
infrastructure/ ← outbound adapters (JPA repositories, catalog bridge)
```

Key decisions:

- Domain purity. `ordering.domain` imports nothing from Spring or any other layer. All state changes go through explicit methods on `Order` (`pay`, `fulfill`, `cancel`) that enforce the state machine and emit domain events. ArchUnit tests guard this permanently.
- Explicit use-case interfaces. Each operation (`PlaceOrderUseCase`, `PayOrderUseCase`, `GetOrderUseCase`) is a named interface in `port.in`. Controllers depend on the interface, not the implementation — swapping or decorating the service requires no controller changes.
- Outbox pattern. `OrderCommandService` drains domain events into an `outbox_events` table inside the same transaction as the state change. This guarantees at-least-once delivery without a distributed transaction.
- No bidirectional JPA associations. `OrderLineJpaEntity` holds a `@ManyToOne` back-reference to `OrderJpaEntity`, but the domain model (`OrderLine`) has no such coupling. The mapper owns the translation both ways.
- `Order.reconstitute` is a separate static factory used only by the mapper to rehydrate persisted state, keeping the constructor private and preventing accidental creation of orders that skip the `OrderPlaced` event.
- Hard cross-context boundary. `ordering` never imports from `catalog.application` directly. `ProductCatalogAdapter` depends on `ProductQueryPort` (a `port.in` interface in the catalog context), not on `ProductQueryService`. Swapping the catalog implementation (e.g. to an HTTP client) requires only changing the adapter. An ArchUnit rule enforces this permanently.

---

## Testing

### What was validated

| Suite | Class | Tests | Scope |
|---|---|---|---|
| Domain | `MoneyTest` | 6 | Arithmetic, zero/positive predicates |
| Domain | `OrderTest` | 13 | Full state machine, event emission, guards |
| Application | `OrderCommandServiceTest` | 5 | Place + pay happy paths, product-not-found, order-not-found, illegal state |
| Application | `OrderQueryServiceTest` | 2 | Found / not-found |
| API | `OrderControllerTest` | 7 | HTTP status codes, JSON shape, validation errors, exception mapping |
| API | `ProductControllerTest` | 2 | Product list endpoint, empty result |
| Architecture | `HexagonalArchitectureTest` | 14 | Layer isolation, port-must-be-interface rules, no Spring in domain, cross-context boundary |

Total: 48 tests, 0 failures.

### Strategy

- Domain tests are plain JUnit 5 — no Spring context, instantaneous.
- Application service tests use Mockito only (`@ExtendWith(MockitoExtension.class)`). Ports are mocked; no I/O.
- Controller tests use `@WebMvcTest` (slice context) with `@MockitoBean` for use-case ports. Full request/response cycle including validation and the `ApiExceptionHandler`.
- ArchUnit tests use `@AnalyzeClasses` with `DoNotIncludeTests` so only production bytecode is analysed. Rules are declared as `static final` fields and run by the JUnit 5 ArchUnit extension.

---

## Assumptions, Trade-offs & Out of Scope

### Assumptions

- Products are pre-seeded in the database; there is no product creation API.
- Payment and fulfillment are external systems. This service only records the references they provide (`paymentRef`, `fulfillmentRef`).
- Prices are captured at order-placement time from the catalog. Post-placement catalog price changes do not affect existing orders.
- A single currency is assumed throughout; `Money` carries only an amount.

### Trade-offs

- Eager fetch on `OrderJpaEntity.lines`. Simplifies the mapper at the cost of always loading lines. Fine for the current order sizes; would need batching or lazy loading at scale.
- H2 in-process database. Data is non-persistent across restarts. Suitable for development and tests only.
- No authentication or authorization. All endpoints are open.
- Outbox relay not implemented. Records are written to `outbox_events` but nothing polls and publishes them to a message broker.

### Out of Scope

- Order cancellation endpoint (domain logic exists; API endpoint not exposed)
- Fulfillment recording endpoint
- Pagination on product list
- Optimistic locking / concurrency control on order updates
- Integration / end-to-end tests against a real database
- Observability (metrics, tracing, structured logging)
- CI/CD pipeline
