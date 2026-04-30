package com.labr.orderservice.catalog.application.port.in;

import com.labr.orderservice.catalog.domain.Product;
import com.labr.orderservice.catalog.domain.ProductId;

import java.util.List;
import java.util.Optional;

public interface ProductQueryPort {
    List<Product> findAll();

    Optional<Product> findById(ProductId id);
}
