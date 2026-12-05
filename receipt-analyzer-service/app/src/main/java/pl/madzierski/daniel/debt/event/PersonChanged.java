package pl.madzierski.daniel.debt.event;

import pl.madzierski.daniel.event.AggregateChanged;

import java.time.LocalDateTime;
import java.util.UUID;

public record PersonChanged(UUID id, long version, UUID ownerId, String name, LocalDateTime createdDate) implements AggregateChanged {
}
