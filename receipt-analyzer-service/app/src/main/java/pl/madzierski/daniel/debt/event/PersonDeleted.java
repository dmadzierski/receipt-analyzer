package pl.madzierski.daniel.debt.event;

import pl.madzierski.daniel.event.AggregateDeleted;

import java.util.UUID;

public record PersonDeleted(UUID id) implements AggregateDeleted {
}
