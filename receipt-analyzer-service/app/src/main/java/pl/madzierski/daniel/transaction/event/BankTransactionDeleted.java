package pl.madzierski.daniel.transaction.event;

import pl.madzierski.daniel.event.AggregateDeleted;

import java.util.UUID;

public record BankTransactionDeleted(UUID id) implements AggregateDeleted {
}
