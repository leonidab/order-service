package com.labr.orderservice.ordering.domain.model;

import com.labr.orderservice.shared.domain.Money;

import java.util.UUID;

public class OrderLine {

    private final OrderLineId id;
    private final UUID productId;
    private final String productName;
    private final Quantity quantity;
    private final Money unitPrice;
    private final Money subtotal;

    public OrderLine(OrderLineId id, UUID productId, String productName, Quantity quantity, Money unitPrice) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = unitPrice.multiply(quantity.value());
    }

    public OrderLineId getId() { return id; }
    public UUID getProductId() { return productId; }
    public String getProductName() { return productName; }
    public Quantity getQuantity() { return quantity; }
    public Money getUnitPrice() { return unitPrice; }
    public Money getSubtotal() { return subtotal; }
}
