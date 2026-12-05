package pl.madzierski.daniel.transaction.event;

import pl.madzierski.daniel.event.AggregateChanged;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record BankTransactionChanged(
    UUID id,
    long version,
    UUID walletId,
    UUID ownerId,
    LocalDate transactionDate,
    LocalDate bookingDate,
    BigDecimal amount,
    String senderName,
    String senderAccount,
    String recipientName,
    String recipientAccount,
    String description,
    UUID receiptId,
    UUID categoryId,
    UUID transferTransactionId,
    UUID transferWalletId,
    LocalDateTime createdDate
) implements AggregateChanged {
}
