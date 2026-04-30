package com.labr.orderservice.shared.api;

import java.time.Instant;

public record ErrorResponse(String code, String message, Instant timestamp) {
}
