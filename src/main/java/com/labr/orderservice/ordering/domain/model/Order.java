package com.labr.orderservice.ordering.domain.model;

import com.labr.orderservice.ordering.domain.error.EmptyOrderException;
import com.labr.orderservice.ordering.domain.error.IllegalOrderStateException;
import com.labr.orderservice.ordering.domain.event.OrderCancelled;
import com.labr.orderservice.ordering.domain.event.OrderFulfilled;
import com.labr.orderservice.ordering.domain.event.OrderPaid;
import com.labr.orderservice.ordering.domain.event.OrderPlaced;
import com.labr.orderservice.shared.domain.AggregateRoot;
import com.labr.orderservice.shared.domain.Money;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class Order extends AggregateRoot {

    private final OrderId id;
    private final CustomerId customerId;
    private final List<OrderLine> lines;
    private OrderStatus status;
    private final Money total;
    private PaymentRef paymentRef;
    private FulfillmentRef fulfillmentRef;
    private final Instant placedAt;
    private Instant updatedAt;

    private Order(OrderId id, CustomerId customerId, List<OrderLine> lines) {
        this.id = id;
        this.customerId = customerId;
        this.lines = List.copyOf(lines);
        this.status = OrderStatus.PENDING;
        this.total = lines.stream()
                .map(OrderLine::getSubtotal)
                .reduce(new Money(BigDecimal.ZERO), Money::add);
        this.placedAt = Instant.now();
        this.updatedAt = this.placedAt;
    }

    private Order(OrderId id, CustomerId customerId, List<OrderLine> lines,
                  OrderStatus status, Money total, PaymentRef paymentRef,
                  FulfillmentRef fulfillmentRef, Instant placedAt, Instant updatedAt) {
        this.id = id;
        this.customerId = customerId;
        this.lines = List.copyOf(lines);
        this.status = status;
        this.total = total;
        this.paymentRef = paymentRef;
        this.fulfillmentRef = fulfillmentRef;
        this.placedAt = placedAt;
        this.updatedAt = updatedAt;
    }

    public static Order create(CustomerId customerId, List<OrderLine> lines) {
        if (lines == null || lines.isEmpty()) throw new EmptyOrderException();
        var order = new Order(new OrderId(UUID.randomUUID()), customerId, lines);
        order.recordEvent(new OrderPlaced(order.id, order.customerId, order.total, order.placedAt));
        return order;
    }

    public static Order reconstitute(OrderId id, CustomerId customerId, List<OrderLine> lines,
                                     OrderStatus status, Money total, PaymentRef paymentRef,
                                     FulfillmentRef fulfillmentRef, Instant placedAt, Instant updatedAt) {
        return new Order(id, customerId, lines, status, total, paymentRef, fulfillmentRef, placedAt, updatedAt);
    }

    // State machine: PENDING → PAID → FULFILLED, PENDING/PAID → CANCELLED

    public void pay(PaymentRef ref) {
        if (status != OrderStatus.PENDING) {
            throw new IllegalOrderStateException("pay", status);
        }
        this.paymentRef = ref;
        this.status = OrderStatus.PAID;
        this.updatedAt = Instant.now();
        recordEvent(new OrderPaid(id, ref, updatedAt));
    }

    public void fulfill(FulfillmentRef ref) {
        if (status != OrderStatus.PAID) {
            throw new IllegalOrderStateException("fulfill", status);
        }
        this.fulfillmentRef = ref;
        this.status = OrderStatus.FULFILLED;
        this.updatedAt = Instant.now();
        recordEvent(new OrderFulfilled(id, ref, updatedAt));
    }

    public void cancel() {
        if (status == OrderStatus.FULFILLED || status == OrderStatus.CANCELLED) {
            throw new IllegalOrderStateException("cancel", status);
        }
        this.status = OrderStatus.CANCELLED;
        this.updatedAt = Instant.now();
        recordEvent(new OrderCancelled(id, updatedAt));
    }

    public OrderId getId() { return id; }
    public CustomerId getCustomerId() { return customerId; }
    public List<OrderLine> getLines() { return lines; }
    public OrderStatus getStatus() { return status; }
    public Money getTotal() { return total; }
    public PaymentRef getPaymentRef() { return paymentRef; }
    public FulfillmentRef getFulfillmentRef() { return fulfillmentRef; }
    public Instant getPlacedAt() { return placedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
