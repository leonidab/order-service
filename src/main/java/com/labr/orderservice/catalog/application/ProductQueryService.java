package com.labr.orderservice.catalog.application;

import com.labr.orderservice.catalog.application.port.in.ProductQueryPort;
import com.labr.orderservice.catalog.application.port.out.ProductRepository;
import com.labr.orderservice.catalog.domain.Product;
import com.labr.orderservice.catalog.domain.ProductId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProductQueryService implements ProductQueryPort {

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public Optional<Product> findById(ProductId id) {
        return productRepository.findById(id);
    }
}
