package com.labr.orderservice.ordering.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID customerId,
        String status,
        BigDecimal total,
        List<OrderLineResponse> lines,
        String paymentRef,
        String fulfillmentRef,
        Instant placedAt,
        Instant updatedAt
) {}
