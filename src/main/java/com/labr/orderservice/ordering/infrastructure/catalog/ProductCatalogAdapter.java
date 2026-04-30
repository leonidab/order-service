package com.labr.orderservice.ordering.infrastructure.catalog;

import com.labr.orderservice.catalog.application.port.in.ProductQueryPort;
import com.labr.orderservice.catalog.domain.ProductId;
import com.labr.orderservice.ordering.application.port.out.ProductCatalog;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class ProductCatalogAdapter implements ProductCatalog {

    private final ProductQueryPort productQueryPort;

    public ProductCatalogAdapter(ProductQueryPort productQueryPort) {
        this.productQueryPort = productQueryPort;
    }

    @Override
    public Optional<ProductCatalog.ProductData> findById(UUID productId) {
        return productQueryPort.findById(new ProductId(productId))
                .map(p -> new ProductCatalog.ProductData(p.getId().value(), p.getName(), p.getPrice().amount()));
    }
}
