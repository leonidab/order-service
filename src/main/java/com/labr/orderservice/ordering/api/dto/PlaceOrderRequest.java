package com.labr.orderservice.ordering.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record PlaceOrderRequest(
        @NotNull UUID customerId,
        @NotEmpty @Valid List<LineItemRequest> lines
) {
    public record LineItemRequest(
            @NotNull UUID productId,
            @jakarta.validation.constraints.Min(1) int quantity
    ) {}
}
