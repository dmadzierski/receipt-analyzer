package pl.madzierski.daniel.debt.event;

import pl.madzierski.daniel.event.AggregateChanged;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record DebtChanged(UUID id, long version, UUID ownerId, UUID walletId, UUID personId, UUID transactionId, BigDecimal amount,
                          LocalDateTime createdDate) implements AggregateChanged {
}
