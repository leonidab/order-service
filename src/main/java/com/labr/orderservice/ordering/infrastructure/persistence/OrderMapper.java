package com.labr.orderservice.ordering.infrastructure.persistence;

import com.labr.orderservice.ordering.domain.event.OrderCancelled;
import com.labr.orderservice.ordering.domain.event.OrderFulfilled;
import com.labr.orderservice.ordering.domain.event.OrderPaid;
import com.labr.orderservice.ordering.domain.event.OrderPlaced;
import com.labr.orderservice.ordering.domain.model.CustomerId;
import com.labr.orderservice.ordering.domain.model.FulfillmentRef;
import com.labr.orderservice.ordering.domain.model.Order;
import com.labr.orderservice.ordering.domain.model.OrderId;
import com.labr.orderservice.ordering.domain.model.OrderLine;
import com.labr.orderservice.ordering.domain.model.OrderLineId;
import com.labr.orderservice.ordering.domain.model.PaymentRef;
import com.labr.orderservice.ordering.domain.model.Quantity;
import com.labr.orderservice.shared.domain.DomainEvent;
import com.labr.orderservice.shared.domain.Money;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderJpaEntity toJpa(Order order) {
        var entity = new OrderJpaEntity();
        entity.setId(order.getId().value());
        entity.setCustomerId(order.getCustomerId().value());
        entity.setStatus(order.getStatus());
        entity.setTotalAmount(order.getTotal().amount());
        entity.setPaymentRef(order.getPaymentRef() != null ? order.getPaymentRef().value() : null);
        entity.setFulfillmentRef(order.getFulfillmentRef() != null ? order.getFulfillmentRef().value() : null);
        entity.setPlacedAt(order.getPlacedAt());
        entity.setUpdatedAt(order.getUpdatedAt());

        var lineEntities = order.getLines().stream().map(line -> {
            var lineEntity = new OrderLineJpaEntity();
            lineEntity.setId(line.getId().value());
            lineEntity.setOrder(entity);
            lineEntity.setProductId(line.getProductId());
            lineEntity.setProductName(line.getProductName());
            lineEntity.setQuantity(line.getQuantity().value());
            lineEntity.setUnitPrice(line.getUnitPrice().amount());
            lineEntity.setSubtotal(line.getSubtotal().amount());
            return lineEntity;
        }).toList();

        entity.setLines(lineEntities);
        return entity;
    }

    public String toPayload(DomainEvent event) {
        return switch (event) {
            case OrderPlaced e -> "{\"orderId\":\"%s\",\"customerId\":\"%s\",\"total\":%s,\"occurredAt\":\"%s\"}"
                    .formatted(e.orderId().value(), e.customerId().value(), e.total().amount(), e.occurredAt());
            case OrderPaid e -> "{\"orderId\":\"%s\",\"paymentRef\":\"%s\",\"occurredAt\":\"%s\"}"
                    .formatted(e.orderId().value(), e.paymentRef().value(), e.occurredAt());
            case OrderFulfilled e -> "{\"orderId\":\"%s\",\"fulfillmentRef\":\"%s\",\"occurredAt\":\"%s\"}"
                    .formatted(e.orderId().value(), e.fulfillmentRef().value(), e.occurredAt());
            case OrderCancelled e -> "{\"orderId\":\"%s\",\"occurredAt\":\"%s\"}"
                    .formatted(e.orderId().value(), e.occurredAt());
            default -> "{}";
        };
    }

    public Order toDomain(OrderJpaEntity entity) {
        var lines = entity.getLines().stream().map(l -> new OrderLine(
                new OrderLineId(l.getId()),
                l.getProductId(),
                l.getProductName(),
                new Quantity(l.getQuantity()),
                new Money(l.getUnitPrice())
        )).toList();

        return Order.reconstitute(
                new OrderId(entity.getId()),
                new CustomerId(entity.getCustomerId()),
                lines,
                entity.getStatus(),
                new Money(entity.getTotalAmount()),
                entity.getPaymentRef() != null ? new PaymentRef(entity.getPaymentRef()) : null,
                entity.getFulfillmentRef() != null ? new FulfillmentRef(entity.getFulfillmentRef()) : null,
                entity.getPlacedAt(),
                entity.getUpdatedAt()
        );
    }
}
