package pl.madzierski.daniel.transaction.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CategorySpendingDto(
    UUID categoryId,
    BigDecimal amount,
    UUID transactionId,
    LocalDate transactionDate,
    String counterparty,
    String description,
    boolean receiptItem,
    UUID productId,
    String itemName
) {
}
