package com.labr.orderservice.ordering.domain.model;

public record PaymentRef(String value) {
    public PaymentRef {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("PaymentRef must not be blank");
    }
}
