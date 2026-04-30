package com.labr.orderservice.ordering.application.service;

import com.labr.orderservice.catalog.domain.error.ProductNotFoundException;
import com.labr.orderservice.ordering.application.port.in.PayOrderUseCase;
import com.labr.orderservice.ordering.application.port.in.PlaceOrderUseCase;
import com.labr.orderservice.ordering.application.port.out.OrderRepository;
import com.labr.orderservice.ordering.application.port.out.OutboxRepository;
import com.labr.orderservice.ordering.application.port.out.ProductCatalog;
import com.labr.orderservice.ordering.domain.error.IllegalOrderStateException;
import com.labr.orderservice.ordering.domain.error.OrderNotFoundException;
import com.labr.orderservice.ordering.domain.model.*;
import com.labr.orderservice.shared.domain.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderCommandServiceTest {

    @Mock OrderRepository orderRepository;
    @Mock ProductCatalog productCatalog;
    @Mock OutboxRepository outboxRepository;

    @InjectMocks OrderCommandService service;

    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final UUID CUSTOMER_ID = UUID.randomUUID();

    @Test
    void place_createsOrderAndSavesWithOutboxEvent() {
        when(productCatalog.findById(PRODUCT_ID))
                .thenReturn(Optional.of(new ProductCatalog.ProductData(PRODUCT_ID, "Widget", new BigDecimal("10.00"))));

        var command = new PlaceOrderUseCase.Command(
                CUSTOMER_ID,
                List.of(new PlaceOrderUseCase.Command.LineItem(PRODUCT_ID, 2))
        );

        var order = service.place(command);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getTotal().amount()).isEqualByComparingTo("20.00");

        verify(orderRepository).save(order);
        verify(outboxRepository).store(eq("Order"), eq(order.getId().value().toString()), any());
    }

    @Test
    void place_whenProductNotFound_throwsProductNotFoundException() {
        when(productCatalog.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        var command = new PlaceOrderUseCase.Command(
                CUSTOMER_ID,
                List.of(new PlaceOrderUseCase.Command.LineItem(PRODUCT_ID, 1))
        );

        assertThatThrownBy(() -> service.place(command))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void pay_transitionsOrderToPaidAndSaves() {
        var order = pendingOrder();
        when(orderRepository.findById(new OrderId(order.getId().value())))
                .thenReturn(Optional.of(order));

        var result = service.pay(new PayOrderUseCase.Command(order.getId().value(), "PAY-001"));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(result.getPaymentRef()).isEqualTo(new PaymentRef("PAY-001"));
        verify(orderRepository).save(result);
    }

    @Test
    void pay_whenOrderNotFound_throwsOrderNotFoundException() {
        var orderId = UUID.randomUUID();
        when(orderRepository.findById(new OrderId(orderId))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.pay(new PayOrderUseCase.Command(orderId, "PAY-001")))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void pay_whenOrderAlreadyPaid_throwsIllegalOrderStateException() {
        var order = pendingOrder();
        order.pay(new PaymentRef("PAY-FIRST"));
        order.pullEvents();
        when(orderRepository.findById(new OrderId(order.getId().value())))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.pay(new PayOrderUseCase.Command(order.getId().value(), "PAY-SECOND")))
                .isInstanceOf(IllegalOrderStateException.class);
    }

    private Order pendingOrder() {
        var line = new OrderLine(
                new OrderLineId(UUID.randomUUID()),
                PRODUCT_ID,
                "Widget",
                new Quantity(1),
                new Money(new BigDecimal("10.00"))
        );
        var order = Order.create(new CustomerId(CUSTOMER_ID), List.of(line));
        order.pullEvents();
        return order;
    }
}
