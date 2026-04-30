package com.labr.orderservice.shared.domain;

import java.time.Instant;

public interface DomainEvent {

    Instant occurredAt();
}
