package com.labr.orderservice.shared.domain;

import java.util.ArrayList;
import java.util.List;

public abstract class AggregateRoot {

    private final List<DomainEvent> pendingEvents = new ArrayList<>();

    protected void recordEvent(DomainEvent domainEvent) {
        pendingEvents.add(domainEvent);
    }

    public List<DomainEvent> pullEvents() {
        var snapshot = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return snapshot;
    }
}
