package com.labr.orderservice.ordering.application.service;

import com.labr.orderservice.ordering.application.port.out.OrderRepository;
import com.labr.orderservice.ordering.domain.error.OrderNotFoundException;
import com.labr.orderservice.ordering.domain.model.CustomerId;
import com.labr.orderservice.ordering.domain.model.Order;
import com.labr.orderservice.ordering.domain.model.OrderId;
import com.labr.orderservice.ordering.domain.model.OrderLine;
import com.labr.orderservice.ordering.domain.model.OrderLineId;
import com.labr.orderservice.ordering.domain.model.Quantity;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderQueryServiceTest {

    @Mock OrderRepository orderRepository;
    @InjectMocks OrderQueryService service;

    @Test
    void get_returnsOrderWhenFound() {
        var order = sampleOrder();
        when(orderRepository.findById(new OrderId(order.getId().value())))
                .thenReturn(Optional.of(order));

        var result = service.get(order.getId().value());

        assertThat(result.getId()).isEqualTo(order.getId());
    }

    @Test
    void get_throwsOrderNotFoundExceptionWhenMissing() {
        var id = UUID.randomUUID();
        when(orderRepository.findById(new OrderId(id))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id))
                .isInstanceOf(OrderNotFoundException.class);
    }

    private Order sampleOrder() {
        var line = new OrderLine(
                new OrderLineId(UUID.randomUUID()),
                UUID.randomUUID(),
                "Widget",
                new Quantity(1),
                new Money(new BigDecimal("5.00"))
        );
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line));
        order.pullEvents();
        return order;
    }
}
