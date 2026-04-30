package com.labr.orderservice.ordering.infrastructure.outbox;

import com.labr.orderservice.ordering.application.port.out.OutboxRepository;
import com.labr.orderservice.ordering.infrastructure.persistence.OrderMapper;
import com.labr.orderservice.shared.domain.DomainEvent;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class OutboxRepositoryAdapter implements OutboxRepository {

    private final SpringDataOutboxRepository outboxRepository;
    private final OrderMapper orderMapper;

    public OutboxRepositoryAdapter(SpringDataOutboxRepository outboxRepository, OrderMapper orderMapper) {
        this.outboxRepository = outboxRepository;
        this.orderMapper = orderMapper;
    }

    @Override
    public void store(String aggregateType, String aggregateId, DomainEvent event) {
        var record = new OutboxRecord();
        record.setId(UUID.randomUUID());
        record.setAggregateType(aggregateType);
        record.setAggregateId(aggregateId);
        record.setEventType(event.getClass().getSimpleName());
        record.setPayload(orderMapper.toPayload(event));
        record.setOccurredAt(event.occurredAt());
        outboxRepository.save(record);
    }
}
