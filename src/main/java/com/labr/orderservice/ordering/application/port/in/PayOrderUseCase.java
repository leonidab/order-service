package com.labr.orderservice.ordering.application.port.in;

import com.labr.orderservice.ordering.domain.model.Order;

import java.util.UUID;

public interface PayOrderUseCase {

    record Command(UUID orderId, String paymentRef) {}

    Order pay(Command command);
}
