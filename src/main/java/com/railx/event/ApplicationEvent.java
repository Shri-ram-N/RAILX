package com.railx.event;

import java.time.Instant;

public abstract class ApplicationEvent {
    private final Instant occurredAt;

    public ApplicationEvent() {
        this.occurredAt = Instant.now();
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
