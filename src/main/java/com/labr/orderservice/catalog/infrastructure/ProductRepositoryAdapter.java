package com.labr.orderservice.catalog.infrastructure;

import com.labr.orderservice.catalog.application.port.out.ProductRepository;
import com.labr.orderservice.catalog.domain.Product;
import com.labr.orderservice.catalog.domain.ProductId;
import com.labr.orderservice.shared.domain.Money;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class ProductRepositoryAdapter implements ProductRepository {

    private final SpringDataProductRepository springDataProductRepository;

    public ProductRepositoryAdapter(SpringDataProductRepository springDataProductRepository) {
        this.springDataProductRepository = springDataProductRepository;
    }

    @Override
    public List<Product> findAll() {
        return springDataProductRepository.findAll().stream()
                .map(e -> new Product(new ProductId(e.getId()), e.getName(), new Money(e.getPrice())))
                .toList();
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return springDataProductRepository.findById(id.value())
                .map(e -> new Product(new ProductId(e.getId()), e.getName(), new Money(e.getPrice())));
    }
}
