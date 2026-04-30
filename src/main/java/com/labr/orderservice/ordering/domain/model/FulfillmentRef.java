package com.labr.orderservice.ordering.domain.model;

public record FulfillmentRef(String value) {
    public FulfillmentRef {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("FulfillmentRef must not be blank");
    }
}
