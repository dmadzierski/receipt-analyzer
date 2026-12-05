package pl.madzierski.daniel.transaction;

import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

interface BankTransactionRepository {
    BankTransaction save(BankTransaction transaction);

    Optional<BankTransaction> findAccessible(UUID transactionId, UserQuery user);

    Set<String> findExistingImportKeys(UUID walletId, Collection<String> importKeys);

    boolean isReceiptAttached(UUID receiptId);

    List<BankTransaction> findAllByReceiptId(UUID receiptId);

    Set<UUID> findAttachedReceiptIds(Collection<UUID> receiptIds);

    boolean isCategoryUsed(UUID categoryId);

    List<BankTransaction> findTransferCandidates(UUID walletId, BigDecimal amount, LocalDate from, LocalDate to);

    void deleteById(UUID transactionId);
}
