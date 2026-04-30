package com.labr.orderservice.catalog.domain;

import java.util.UUID;

public record ProductId(UUID value) {
    public ProductId {
        if (value == null) throw new IllegalArgumentException("ProductId must not be null");
    }
}
