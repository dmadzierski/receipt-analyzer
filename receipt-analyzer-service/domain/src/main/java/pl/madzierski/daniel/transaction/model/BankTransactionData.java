package pl.madzierski.daniel.transaction.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BankTransactionData(
    LocalDate transactionDate,
    LocalDate bookingDate,
    BigDecimal amount,
    String senderName,
    String senderAccount,
    String recipientName,
    String recipientAccount,
    String description
) {
}
