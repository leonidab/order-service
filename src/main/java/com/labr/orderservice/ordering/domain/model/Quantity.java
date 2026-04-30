package com.labr.orderservice.ordering.domain.model;

public record Quantity(int value) {
    public Quantity {
        if (value <= 0) throw new IllegalArgumentException("Quantity must be positive, got: " + value);
    }
}
