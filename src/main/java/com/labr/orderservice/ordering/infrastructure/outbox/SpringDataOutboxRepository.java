package com.labr.orderservice.ordering.infrastructure.outbox;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataOutboxRepository extends JpaRepository<OutboxRecord, UUID> {
}
