package com.labr.orderservice.ordering.domain.event;

import com.labr.orderservice.ordering.domain.model.FulfillmentRef;
import com.labr.orderservice.ordering.domain.model.OrderId;
import com.labr.orderservice.shared.domain.DomainEvent;

import java.time.Instant;

public record OrderFulfilled(OrderId orderId, FulfillmentRef fulfillmentRef, Instant occurredAt)
        implements DomainEvent {
}
