package com.labr.orderservice.ordering.api.dto;

import jakarta.validation.constraints.NotBlank;

public record PayOrderRequest(@NotBlank String paymentRef) {
}
