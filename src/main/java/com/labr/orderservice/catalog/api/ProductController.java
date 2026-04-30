package com.labr.orderservice.catalog.api;

import com.labr.orderservice.catalog.api.dto.ProductResponse;
import com.labr.orderservice.catalog.application.ProductQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController{

    private final ProductQueryService productQueryService;

    public ProductController(ProductQueryService productQueryService) {
        this.productQueryService = productQueryService;
    }

    @GetMapping
    public List<ProductResponse> listAll() {
        return productQueryService.findAll().stream()
                .map(p -> new ProductResponse(p.getId().value(), p.getName(), p.getPrice().amount()))
                .toList();
    }
}
