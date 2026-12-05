package pl.madzierski.daniel.debt.event;

import pl.madzierski.daniel.event.AggregateChanged;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record DebtChanged(UUID id, long version, UUID ownerId, UUID personId, UUID transactionId, BigDecimal amount,
                          BigDecimal returnedAmount, LocalDateTime createdDate) implements AggregateChanged {
}
