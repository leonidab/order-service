package com.labr.orderservice.ordering.infrastructure.persistence;

import com.labr.orderservice.ordering.application.port.out.OrderRepository;
import com.labr.orderservice.ordering.domain.model.Order;
import com.labr.orderservice.ordering.domain.model.OrderId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class OrderRepositoryAdapter implements OrderRepository {

    private final SpringDataOrderRepository springDataOrderRepository;
    private final OrderMapper orderMapper;

    public OrderRepositoryAdapter(SpringDataOrderRepository springDataOrderRepository, OrderMapper orderMapper) {
        this.springDataOrderRepository = springDataOrderRepository;
        this.orderMapper = orderMapper;
    }

    @Override
    public void save(Order order) {
        springDataOrderRepository.findById(order.getId().value()).ifPresentOrElse(
                existing -> {
                    existing.setStatus(order.getStatus());
                    existing.setPaymentRef(order.getPaymentRef() != null ? order.getPaymentRef().value() : null);
                    existing.setFulfillmentRef(order.getFulfillmentRef() != null ? order.getFulfillmentRef().value() : null);
                    existing.setUpdatedAt(order.getUpdatedAt());
                    springDataOrderRepository.save(existing);
                },
                () -> springDataOrderRepository.save(orderMapper.toJpa(order))
        );
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return springDataOrderRepository.findById(id.value()).map(orderMapper::toDomain);
    }
}
