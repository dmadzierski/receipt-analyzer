package pl.madzierski.daniel.debt.event;

import pl.madzierski.daniel.event.AggregateDeleted;

import java.util.UUID;

public record RepaymentDeleted(UUID id) implements AggregateDeleted {
}
