package pl.madzierski.daniel.debt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.debt.DebtQueryRepository;
import pl.madzierski.daniel.debt.model.DebtDto;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface MongoDebtRepository extends MongoRepository<MongoDebt, UUID> {
    List<MongoDebt> findAllByWalletIdInAndOwnerId(Collection<UUID> walletIds, UUID ownerId);

    List<MongoDebt> findAllByTransactionIdInAndOwnerId(Collection<UUID> transactionIds, UUID ownerId);
}

@Repository
@RequiredArgsConstructor
class DebtQueryRepositoryImpl implements DebtQueryRepository {

    private final MongoDebtRepository repository;

    @Override
    public List<DebtDto> findAllByWallets(Collection<UUID> walletIds, UUID ownerId) {
        return repository.findAllByWalletIdInAndOwnerId(walletIds, ownerId).stream().map(MongoDebt::toDto).toList();
    }

    @Override
    public List<DebtDto> findAllByTransactionIds(Collection<UUID> transactionIds, UUID ownerId) {
        return repository.findAllByTransactionIdInAndOwnerId(transactionIds, ownerId).stream().map(MongoDebt::toDto).toList();
    }
}
