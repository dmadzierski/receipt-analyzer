package pl.madzierski.daniel.transaction.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record GetWalletTransactionsResponse(List<Transaction> transactions) {

    public GetWalletTransactionsResponse(Collection<BankTransactionDto> transactions, Map<UUID, String> receiptNames,
                                         Map<UUID, Map<UUID, BigDecimal>> receiptCategoryAmounts) {
        this(transactions.stream()
            .map(dto -> new Transaction(dto, dto.receiptId() == null ? null : receiptNames.get(dto.receiptId()),
                dto.receiptId() == null ? Map.of() : receiptCategoryAmounts.getOrDefault(dto.receiptId(), Map.of())))
            .toList());
    }

    public record Transaction(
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
        String receiptName,
        UUID categoryId,
        UUID transferTransactionId,
        UUID transferWalletId,
        List<ReceiptCategory> receiptCategories
    ) {
        Transaction(BankTransactionDto dto, String receiptName, Map<UUID, BigDecimal> receiptCategoryAmounts) {
            this(dto.id(), dto.version(), dto.transactionDate(), dto.bookingDate(), dto.amount(),
                dto.senderName(), dto.senderAccount(), dto.recipientName(), dto.recipientAccount(), dto.description(),
                dto.receiptId(), receiptName, dto.categoryId(), dto.transferTransactionId(), dto.transferWalletId(),
                receiptCategoryAmounts.entrySet().stream()
                    .map(entry -> new ReceiptCategory(entry.getKey(), entry.getValue()))
                    .sorted(Comparator.comparing(ReceiptCategory::amount).reversed())
                    .toList());
        }

        public record ReceiptCategory(UUID categoryId, BigDecimal amount) {
        }
    }
}
