package com.labr.orderservice.ordering.application.port.out;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface ProductCatalog {

    record ProductData(UUID id, String name, BigDecimal price) {}

    Optional<ProductData> findById(UUID productId);
}
