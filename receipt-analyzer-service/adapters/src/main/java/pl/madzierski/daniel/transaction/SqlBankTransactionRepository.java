package pl.madzierski.daniel.transaction;

import lombok.AllArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.event.EventPublisher;
import pl.madzierski.daniel.transaction.event.BankTransactionDeleted;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

interface SqlBankTransactionRepository extends JpaRepository<SqlBankTransaction, UUID> {
    Optional<SqlBankTransaction> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("SELECT t.importKey FROM SqlBankTransaction t WHERE t.walletId = :walletId AND t.importKey IN (:importKeys)")
    List<String> findImportKeys(UUID walletId, Collection<String> importKeys);

    boolean existsByReceiptId(UUID receiptId);

    List<SqlBankTransaction> findAllByReceiptId(UUID receiptId);

    @Query("SELECT t.receiptId FROM SqlBankTransaction t WHERE t.receiptId IN (:receiptIds)")
    List<UUID> findReceiptIds(Collection<UUID> receiptIds);

    boolean existsByCategoryId(UUID categoryId);

    @Query("SELECT t FROM SqlBankTransaction t WHERE t.walletId = :walletId AND t.amount = :amount AND t.transferTransactionId IS NULL "
        + "AND t.transactionDate BETWEEN :from AND :to")
    List<SqlBankTransaction> findTransferCandidates(UUID walletId, BigDecimal amount, LocalDate from, LocalDate to);
}

@Repository
@AllArgsConstructor
class BankTransactionRepositoryImpl implements BankTransactionRepository {
    private final SqlBankTransactionRepository repository;
    private final EventPublisher eventPublisher;

    @Override
    public BankTransaction save(BankTransaction transaction) {
        SqlBankTransaction saved = repository.save(SqlBankTransaction.fromBankTransaction(transaction));
        eventPublisher.publishLatest(saved.getId(), () -> TransactionEventMapper.changed(saved.toBankTransaction()));
        return saved.toBankTransaction();
    }

    @Override
    public Optional<BankTransaction> findAccessible(UUID transactionId, UserQuery user) {
        return repository.findByIdAndOwnerId(transactionId, user.id()).map(SqlBankTransaction::toBankTransaction);
    }

    @Override
    public Set<String> findExistingImportKeys(UUID walletId, Collection<String> importKeys) {
        if (importKeys.isEmpty()) return Set.of();
        return new HashSet<>(repository.findImportKeys(walletId, importKeys));
    }

    @Override
    public boolean isReceiptAttached(UUID receiptId) {
        return repository.existsByReceiptId(receiptId);
    }

    @Override
    public List<BankTransaction> findAllByReceiptId(UUID receiptId) {
        return repository.findAllByReceiptId(receiptId).stream().map(SqlBankTransaction::toBankTransaction).toList();
    }

    @Override
    public Set<UUID> findAttachedReceiptIds(Collection<UUID> receiptIds) {
        return new HashSet<>(repository.findReceiptIds(receiptIds));
    }

    @Override
    public boolean isCategoryUsed(UUID categoryId) {
        return repository.existsByCategoryId(categoryId);
    }

    @Override
    public List<BankTransaction> findTransferCandidates(UUID walletId, BigDecimal amount, LocalDate from, LocalDate to) {
        return repository.findTransferCandidates(walletId, amount, from, to).stream().map(SqlBankTransaction::toBankTransaction).toList();
    }

    @Override
    public void deleteById(UUID transactionId) {
        repository.deleteById(transactionId);
        eventPublisher.publish(new BankTransactionDeleted(transactionId));
    }
}
