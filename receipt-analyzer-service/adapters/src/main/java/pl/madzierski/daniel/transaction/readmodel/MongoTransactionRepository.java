package pl.madzierski.daniel.transaction.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.transaction.TransactionQueryRepository;
import pl.madzierski.daniel.transaction.model.BankTransactionDto;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface MongoTransactionRepository extends MongoRepository<MongoTransaction, UUID> {
    @Query("{ walletId: ?0, ownerId: ?1, transactionDate: { $gte: ?2, $lt: ?3 } }")
    List<MongoTransaction> findInPeriod(UUID walletId, UUID ownerId, LocalDate from, LocalDate to, Sort sort);

    @Query("{ walletId: { $in: ?0 }, ownerId: ?1, transactionDate: { $gte: ?2, $lt: ?3 } }")
    List<MongoTransaction> findInPeriod(Collection<UUID> walletIds, UUID ownerId, LocalDate from, LocalDate to);

    List<MongoTransaction> findAllByIdInAndOwnerId(Collection<UUID> ids, UUID ownerId);

    @Query("{ walletId: ?0, ownerId: ?1, transferTransactionId: null }")
    List<MongoTransaction> findNotTransfers(UUID walletId, UUID ownerId, Sort sort);
}

@Repository
@RequiredArgsConstructor
class TransactionQueryRepositoryImpl implements TransactionQueryRepository {

    private final MongoTransactionRepository repository;

    @Override
    public Collection<BankTransactionDto> findAllByWallet(UUID walletId, UUID ownerId, LocalDate from, LocalDate to) {
        return repository.findInPeriod(walletId, ownerId, from, to, Sort.by(Sort.Direction.DESC, "transactionDate")).stream()
            .map(MongoTransaction::toDto)
            .toList();
    }

    @Override
    public Collection<BankTransactionDto> findAllByWallets(Collection<UUID> walletIds, UUID ownerId, LocalDate from, LocalDate to) {
        return repository.findInPeriod(walletIds, ownerId, from, to).stream()
            .map(MongoTransaction::toDto)
            .toList();
    }

    @Override
    public List<BankTransactionDto> findAllByIds(Collection<UUID> transactionIds, UUID ownerId) {
        return repository.findAllByIdInAndOwnerId(transactionIds, ownerId).stream().map(MongoTransaction::toDto).toList();
    }

    @Override
    public List<BankTransactionDto> findIncoming(UUID walletId, UUID ownerId) {
        return repository.findNotTransfers(walletId, ownerId, Sort.by(Sort.Direction.DESC, "transactionDate")).stream()
            .map(MongoTransaction::toDto)
            .filter(transaction -> transaction.amount().signum() > 0)
            .toList();
    }
}
