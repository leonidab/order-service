package com.labr.orderservice.ordering.domain.model;

import java.util.UUID;

public record OrderLineId(UUID value) {
    public OrderLineId {
        if (value == null) throw new IllegalArgumentException("OrderLineId must not be null");
    }
}
