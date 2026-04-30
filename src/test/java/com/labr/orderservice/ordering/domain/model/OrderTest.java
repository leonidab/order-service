package com.labr.orderservice.ordering.domain.model;

import com.labr.orderservice.ordering.domain.error.EmptyOrderException;
import com.labr.orderservice.ordering.domain.error.IllegalOrderStateException;
import com.labr.orderservice.ordering.domain.event.OrderCancelled;
import com.labr.orderservice.ordering.domain.event.OrderFulfilled;
import com.labr.orderservice.ordering.domain.event.OrderPaid;
import com.labr.orderservice.ordering.domain.event.OrderPlaced;
import com.labr.orderservice.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    private static OrderLine line(int qty, String price) {
        return new OrderLine(
                new OrderLineId(UUID.randomUUID()),
                UUID.randomUUID(),
                "Widget",
                new Quantity(qty),
                new Money(new BigDecimal(price))
        );
    }

    @Test
    void create_setsStatusPendingAndRecordsPlacedEvent() {
        var customerId = new CustomerId(UUID.randomUUID());
        var order = Order.create(customerId, List.of(line(2, "5.00")));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getCustomerId()).isEqualTo(customerId);
        assertThat(order.getTotal().amount()).isEqualByComparingTo("10.00");

        var events = order.pullEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(OrderPlaced.class);
    }

    @Test
    void create_withEmptyLines_throwsEmptyOrderException() {
        assertThatThrownBy(() -> Order.create(new CustomerId(UUID.randomUUID()), List.of()))
                .isInstanceOf(EmptyOrderException.class);
    }

    @Test
    void create_withNullLines_throwsEmptyOrderException() {
        assertThatThrownBy(() -> Order.create(new CustomerId(UUID.randomUUID()), null))
                .isInstanceOf(EmptyOrderException.class);
    }

    @Test
    void create_totalIsSumOfLineSubtotals() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(
                line(3, "10.00"),
                line(2, "5.00")
        ));
        assertThat(order.getTotal().amount()).isEqualByComparingTo("40.00");
    }

    @Test
    void pay_transitionsToPaidAndRecordsEvent() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "9.99")));
        order.pullEvents();

        order.pay(new PaymentRef("PAY-001"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getPaymentRef()).isEqualTo(new PaymentRef("PAY-001"));

        var events = order.pullEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(OrderPaid.class);
    }

    @Test
    void pay_whenNotPending_throwsIllegalOrderStateException() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.pay(new PaymentRef("PAY-X"));
        order.pullEvents();

        assertThatThrownBy(() -> order.pay(new PaymentRef("PAY-Y")))
                .isInstanceOf(IllegalOrderStateException.class);
    }

    @Test
    void fulfill_transitionsToFulfilledAndRecordsEvent() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.pay(new PaymentRef("PAY-001"));
        order.pullEvents();

        order.fulfill(new FulfillmentRef("SHIP-001"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FULFILLED);
        assertThat(order.getFulfillmentRef()).isEqualTo(new FulfillmentRef("SHIP-001"));

        var events = order.pullEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(OrderFulfilled.class);
    }

    @Test
    void fulfill_whenNotPaid_throwsIllegalOrderStateException() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.pullEvents();

        assertThatThrownBy(() -> order.fulfill(new FulfillmentRef("SHIP-001")))
                .isInstanceOf(IllegalOrderStateException.class);
    }

    @Test
    void cancel_fromPending_transitionsToCancelled() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.pullEvents();

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        var events = order.pullEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(OrderCancelled.class);
    }

    @Test
    void cancel_fromPaid_transitionsToCancelled() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.pay(new PaymentRef("PAY-001"));
        order.pullEvents();

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void cancel_fromFulfilled_throwsIllegalOrderStateException() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.pay(new PaymentRef("PAY-001"));
        order.fulfill(new FulfillmentRef("SHIP-001"));

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalOrderStateException.class);
    }

    @Test
    void cancel_fromCancelled_throwsIllegalOrderStateException() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        order.cancel();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalOrderStateException.class);
    }

    @Test
    void pullEvents_clearsEventList() {
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line(1, "1.00")));
        assertThat(order.pullEvents()).hasSize(1);
        assertThat(order.pullEvents()).isEmpty();
    }
}
