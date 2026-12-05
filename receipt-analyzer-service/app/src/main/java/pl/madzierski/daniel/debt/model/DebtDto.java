package pl.madzierski.daniel.debt.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record DebtDto(UUID id, long version, UUID personId, UUID transactionId, BigDecimal amount, BigDecimal returnedAmount,
                      LocalDateTime createdDate) {
}
