package com.labr.orderservice.ordering.domain.model;

import java.util.UUID;

public record OrderId(UUID value) {
    public OrderId {
        if (value == null) throw new IllegalArgumentException("OrderId must not be null");
    }
}
