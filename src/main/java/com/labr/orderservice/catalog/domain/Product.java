package com.labr.orderservice.catalog.domain;

import com.labr.orderservice.shared.domain.Money;

public class Product {

    private final ProductId id;
    private final String name;
    private final Money price;

    public Product(ProductId id, String name, Money price) {
        this.id = id;
        this.name = name;
        this.price = price;
    }

    public ProductId getId() { return id; }
    public String getName() { return name; }
    public Money getPrice() { return price; }
}
