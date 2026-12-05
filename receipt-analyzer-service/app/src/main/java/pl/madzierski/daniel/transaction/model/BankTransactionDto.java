package pl.madzierski.daniel.transaction.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record BankTransactionDto(
    UUID id,
    long version,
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
    UUID transferWalletId
) {

    public String counterparty() {
        return recipientName != null && !recipientName.isBlank() ? recipientName : senderName;
    }
}
