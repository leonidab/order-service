package com.labr.orderservice.ordering.application.port.in;

import com.labr.orderservice.ordering.domain.model.Order;

import java.util.List;
import java.util.UUID;

public interface PlaceOrderUseCase {

    record Command(UUID customerId, List<LineItem> lines) {
        public record LineItem(UUID productId, int quantity) {}
    }

    Order place(Command command);
}
