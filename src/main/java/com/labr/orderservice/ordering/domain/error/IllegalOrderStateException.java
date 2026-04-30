package com.labr.orderservice.ordering.domain.error;

import com.labr.orderservice.ordering.domain.model.OrderStatus;

public class IllegalOrderStateException extends RuntimeException {
    public IllegalOrderStateException(String action, OrderStatus currentStatus) {
        super("Cannot '" + action + "' an order in status: " + currentStatus);
    }
}
