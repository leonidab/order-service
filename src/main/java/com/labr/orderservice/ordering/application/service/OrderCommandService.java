package com.labr.orderservice.ordering.application.service;

import com.labr.orderservice.catalog.domain.error.ProductNotFoundException;
import com.labr.orderservice.ordering.application.port.in.PayOrderUseCase;
import com.labr.orderservice.ordering.application.port.in.PlaceOrderUseCase;
import com.labr.orderservice.ordering.application.port.out.OrderRepository;
import com.labr.orderservice.ordering.application.port.out.OutboxRepository;
import com.labr.orderservice.ordering.application.port.out.ProductCatalog;
import com.labr.orderservice.ordering.domain.error.OrderNotFoundException;
import com.labr.orderservice.ordering.domain.model.CustomerId;
import com.labr.orderservice.ordering.domain.model.Order;
import com.labr.orderservice.ordering.domain.model.OrderId;
import com.labr.orderservice.ordering.domain.model.OrderLine;
import com.labr.orderservice.ordering.domain.model.OrderLineId;
import com.labr.orderservice.ordering.domain.model.PaymentRef;
import com.labr.orderservice.ordering.domain.model.Quantity;
import com.labr.orderservice.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OrderCommandService
        implements PlaceOrderUseCase, PayOrderUseCase{

    private final OrderRepository orderRepository;
    private final ProductCatalog productCatalog;
    private final OutboxRepository outboxRepository;

    public OrderCommandService(OrderRepository orderRepository, ProductCatalog productCatalog, OutboxRepository outboxRepository) {
        this.orderRepository = orderRepository;
        this.productCatalog = productCatalog;
        this.outboxRepository = outboxRepository;
    }

    @Override
    public Order place(PlaceOrderUseCase.Command command) {
        List<OrderLine> lines = command.lines().stream()
                .map(item -> {
                    var product = productCatalog.findById(item.productId())
                            .orElseThrow(() -> new ProductNotFoundException(item.productId()));
                    return new OrderLine(
                            new OrderLineId(UUID.randomUUID()),
                            product.id(),
                            product.name(),
                            new Quantity(item.quantity()),
                            new Money(product.price())
                    );
                })
                .toList();

        var order = Order.create(new CustomerId(command.customerId()), lines);
        orderRepository.save(order);
        drainToOutbox(order);
        return order;
    }

    @Override
    public Order pay(PayOrderUseCase.Command command) {
        var order = load(command.orderId());
        order.pay(new PaymentRef(command.paymentRef()));
        orderRepository.save(order);
        drainToOutbox(order);
        return order;
    }

    private void drainToOutbox(Order order) {
        var aggregateId = order.getId().value().toString();
        order.pullEvents().forEach(event -> outboxRepository.store("Order", aggregateId, event));
    }

    private Order load(UUID id) {
        return orderRepository.findById(new OrderId(id))
                .orElseThrow(() -> new OrderNotFoundException(id));
    }
}
