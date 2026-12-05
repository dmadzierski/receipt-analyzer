package pl.madzierski.daniel.debt.event;

import pl.madzierski.daniel.event.AggregateChanged;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record RepaymentChanged(UUID id, long version, UUID ownerId, UUID walletId, UUID personId, LocalDate date, BigDecimal amount,
                               String kind, String description, UUID categoryId, UUID transactionId, List<Allocation> allocations,
                               LocalDateTime createdDate) implements AggregateChanged {

    public record Allocation(UUID debtId, BigDecimal amount) {
    }
}
