# Scaling Design: 500k Orders/Day with Downstream Integration

## Load Characteristics

500k orders/day = ~6 orders/second average.  
With a spike factor of 20–30 (flash sales, end-of-day batches) = 120–180 orders/second.

This is moderate load. The bottleneck is not raw throughput, a single PostgreSQL instance canhandle this. The main challenges are:

1. Reliable event delivery to heterogeneous downstream consumers that have different latency, ordering, and consistency requirements
2. Read scalability as order history grows and query patterns diversify
3. Operational resilience under spikes without cascading failures into downstream systems

---

### 1. Replace the Outbox Poller with CDC (Debezium)

https://yektaus.medium.com/using-change-data-capture-and-polling-publisher-in-the-transactional-outbox-pattern-cac5ced14faf

If the choice is between CDC and polling, use CDC, because it can achieve near real time updates and is more reliable (crash between update and polling would lose the update)

The outbox pattern is already in place. The missing piece is the relay — something that reads `outbox_events` and publishes to a message broker.

Use Debezium with PostgreSQL's logical replication (WAL). Debezium tails the write-ahead log directly. It captures every `INSERT` into `outbox_events` with sub-second latency, exactly once, in commit order — even across service restarts or crashes.

https://medium.com/@arijit.mazumdar/beyond-the-basics-of-debezium-for-postgresql-part-1-d1c6952ae110
```
Order write + outbox INSERT  →  PostgreSQL WAL
                                      ↓
                                  Debezium
                                      ↓
                                   Kafka
                          ┌──────────┼──────────┐
                        ERP       DWH        Martech
```

Kafka topic structure:

```
orders.events          ← all order domain events, partitioned by orderId
orders.placed          ← filtered projection for consumers that only care about new orders
orders.state-changes   ← paid / fulfilled / cancelled
```

Partition by `customerId` (not orderId) on `orders.events` — this preserves per-customer event ordering, which matters for personalization and ERP reconciliation.

---

### 2. Service Tier: Stateless Horizontal Scaling

The existing service is already stateless. Under spikes:

- Run 3–5 instances behind a load balancer (Kubernetes `HorizontalPodAutoscaler` on CPU/request rate). 
- Consider Quarkus for better performance if fast scaling is imperative.
- PgBouncer in front of PostgreSQL for connection pooling — at 180 req/sec with 5 instances, raw JDBC connections would exhaust the DB connection limit quickly

No exotic database needed at this scale. PostgreSQL with:
- `orders` table partitioned by `placed_at` (monthly ranges) — keeps query planners fast as rows accumulate
- Index on `(customer_id, placed_at DESC)` for order history queries
- Read replica for all `GET` endpoints (query service reads from replica, command service writes to primary)

---

### 3. Downstream Consumers

Each consumer is a separate Kafka consumer group — they scale, fail, and replay independently without affecting each other or the order service.

#### ERP

- Tolerates minutes of latency; prioritises reliability and no duplicates
- Dedicated consumer group on `orders.placed` and `orders.state-changes`; calls the ERP API directly
- On failure: do not commit the offset → Kafka redelivers → retry. After N retries: route to a dead-letter topic and alert ops — does not block the main topic
- Each call includes `orderId` as the external reference key so retries are idempotent

#### Data Warehouse

- Separate consumer group consumes the full event stream and appends rows to a staging schema in the warehouse
- State changes are appended as new rows with a `recorded_at` timestamp, not updates — preserves history and enables point-in-time queries
- Schema changes on the producer side must be coordinated with the warehouse pipeline to avoid silent ingestion failures

#### Martech / Personalization

- Most latency-sensitive consumer group — needs events within seconds of commit
- Subscribes to `orders.placed` and `orders.fulfilled` to trigger downstream flows (confirmation, post-purchase, re-engagement)
- The order service emits once; fan-out to multiple martech tools is the consumer's responsibility, not the service's

---

### 4. Read Path: Separate Query Model

At scale, `GET /api/orders/{id}` and customer order history queries compete with writes on the primary. Two mitigations:

Short term: direct reads to the PostgreSQL read replica. Zero code change, immediate win.

Medium term: materialize a customer order summary read model (Redis or a separate read-optimized Postgres schema) built by consuming `orders.events` from Kafka. This model can be shaped exactly for the query patterns (e.g. last 10 orders per customer, order status denormalized) without joins.

This also removes the read replica as a single point of failure for the query path.

---

## Architecture Diagram

```
                        ┌─────────────────────────────┐
                        │         API Gateway          │
                        │    (rate limiting, auth)     │
                        └──────────────┬──────────────┘
                                       │
                        ┌──────────────▼──────────────┐
                        │   Order Service (3–5 pods)   │
                        │   stateless, autoscaled      │
                        └──────────────┬──────────────┘
                                       │
                             ┌─────────▼──────────┐
                             │  PostgreSQL Primary  │◄── PgBouncer
                             │  orders             │
                             │  order_lines        │
                             │  outbox_events  ────┼──► Debezium (WAL tap)
                             │  products           │
                             └─────────┬──────────┘
                                       │ replication
                             ┌─────────▼──────────┐
                             │  PostgreSQL Replica  │◄── GET queries
                             └────────────────────┘

                    Debezium
                        │
                        ▼
              ┌─────────────────┐
              │      Kafka       │  (partitioned by customerId)
              │  orders.events   │
              └──┬──────────┬───┘
                 │          │        │
          ┌──────▼──┐  ┌────▼────┐  ┌▼──────────┐
          │   ERP   │  │   DWH   │  │  Martech  │
          │consumer │  │connector│  │ consumer  │
          └─────────┘  └─────────┘  └───────────┘

```

---

## What I Would Not Do (Yet)

| Temptation                                                                                                       | Why not                                                                                                                                                            |
|------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Event sourcing (replace DB with event log)                                                                       | 6 orders/sec does not justify the operational complexity. The outbox + Kafka already gives replay and audit without rebuilding the write model.                    |
| Sharding the orders table                                                                                        | Monthly partitioning handles years of data at this volume. Sharding adds cross-shard query complexity with no benefit until 10–100× this scale.                    |
| Separate microservices for ordering vs catalog                                                                   | Bounded contexts are already well-isolated via ports. Split only when independent deployment cadence or team ownership demands it.                                 |
| REST + JSON is sufficient for now. Add GraphQL when client diversity creates a versioning/over-fetching problem. |
| Saga orchestration for distributed transactions                                                                  | Not needed — payment and fulfillment are fire-and-forget references recorded by the service. The service does not coordinate a distributed transaction.            |

---

## Summary of Key Decisions

| Decision                            | Justification                                                                           |
|-------------------------------------|-----------------------------------------------------------------------------------------|
| Debezium CDC over outbox poller     | Eliminates event loss on crash; sub-second latency; no polling gap                      |
| Kafka as integration backbone       | Decouples consumers; enables independent scaling, replay, and schema evolution          |
| Partition Kafka by `customerId`     | Preserves per-customer ordering for ERP reconciliation and martech sequencing           |
| Schema registry (Avro)              | Prevents silent DWH breakage from schema drift                                          |
| Postgres partitioning by month      | Keeps query planner efficient as order table grows to hundreds of millions of rows      |
| Read replica for GET endpoints      | Zero-cost read scale-out; protects write primary from query load                        |
| PgBouncer                           | Prevents connection exhaustion under spike without changing application code            |
| Idempotency keys on order placement | Safe client retries without duplicate orders — essential for mobile/unreliable networks |
