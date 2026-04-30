package com.labr.orderservice.ordering.domain.event;

import com.labr.orderservice.ordering.domain.model.CustomerId;
import com.labr.orderservice.ordering.domain.model.OrderId;
import com.labr.orderservice.shared.domain.DomainEvent;
import com.labr.orderservice.shared.domain.Money;

import java.time.Instant;

public record OrderPlaced(OrderId orderId, CustomerId customerId, Money total, Instant occurredAt)
        implements DomainEvent {
}
