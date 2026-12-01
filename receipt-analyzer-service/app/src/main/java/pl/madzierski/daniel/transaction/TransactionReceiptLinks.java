package pl.madzierski.daniel.transaction;

import lombok.AllArgsConstructor;
import pl.madzierski.daniel.receipt.ReceiptLinks;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

@AllArgsConstructor
class TransactionReceiptLinks implements ReceiptLinks {

    private final BankTransactionRepository transactionRepository;

    @Override
    public void receiptDeleted(UUID receiptId) {
        transactionRepository.findAllByReceiptId(receiptId).forEach(transaction -> {
            transaction.detachReceipt();
            transactionRepository.save(transaction);
        });
    }

    @Override
    public Set<UUID> attachedReceiptIds(Collection<UUID> receiptIds) {
        if (receiptIds.isEmpty()) return Set.of();
        return transactionRepository.findAttachedReceiptIds(receiptIds);
    }
}
