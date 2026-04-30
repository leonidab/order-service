package com.labr.orderservice.ordering.domain.event;

import com.labr.orderservice.ordering.domain.model.OrderId;
import com.labr.orderservice.shared.domain.DomainEvent;

import java.time.Instant;

public record OrderCancelled(OrderId orderId, Instant occurredAt) implements DomainEvent {
}
