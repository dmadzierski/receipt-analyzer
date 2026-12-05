package pl.madzierski.daniel.debt.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RepaymentDto(UUID id, long version, UUID walletId, UUID personId, LocalDate date, BigDecimal amount, RepaymentKind kind,
                           String description, UUID categoryId, UUID transactionId, List<RepaymentAllocation> allocations) {
}
