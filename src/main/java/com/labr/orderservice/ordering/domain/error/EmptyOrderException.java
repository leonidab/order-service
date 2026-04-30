package com.labr.orderservice.ordering.domain.error;

public class EmptyOrderException extends RuntimeException {
    public EmptyOrderException() {
        super("Order must contain at least one line item");
    }
}
