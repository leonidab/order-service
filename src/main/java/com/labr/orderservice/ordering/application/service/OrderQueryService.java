package com.labr.orderservice.ordering.application.service;

import com.labr.orderservice.ordering.application.port.in.GetOrderUseCase;
import com.labr.orderservice.ordering.application.port.out.OrderRepository;
import com.labr.orderservice.ordering.domain.error.OrderNotFoundException;
import com.labr.orderservice.ordering.domain.model.Order;
import com.labr.orderservice.ordering.domain.model.OrderId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderQueryService implements GetOrderUseCase {

    private final OrderRepository orderRepository;

    public OrderQueryService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public Order get(UUID orderId) {
        return orderRepository.findById(new OrderId(orderId))
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
