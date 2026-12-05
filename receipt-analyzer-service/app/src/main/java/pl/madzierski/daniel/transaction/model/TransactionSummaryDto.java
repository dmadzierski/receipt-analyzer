package pl.madzierski.daniel.transaction.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionSummaryDto(UUID id, UUID walletId, LocalDate transactionDate, BigDecimal amount, boolean transfer) {
}
