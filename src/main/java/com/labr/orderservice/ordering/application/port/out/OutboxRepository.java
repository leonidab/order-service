package com.labr.orderservice.ordering.application.port.out;

import com.labr.orderservice.shared.domain.DomainEvent;

public interface OutboxRepository {
    void store(String aggregateType, String aggregateId, DomainEvent event);
}
