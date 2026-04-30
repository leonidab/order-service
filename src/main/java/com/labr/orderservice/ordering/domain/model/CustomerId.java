package com.labr.orderservice.ordering.domain.model;

import java.util.UUID;

public record CustomerId(UUID value) {
    public CustomerId {
        if (value == null) throw new IllegalArgumentException("CustomerId must not be null");
    }
}
