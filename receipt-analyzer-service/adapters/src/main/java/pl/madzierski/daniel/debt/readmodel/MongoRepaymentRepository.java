package pl.madzierski.daniel.debt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.debt.RepaymentQueryRepository;
import pl.madzierski.daniel.debt.model.RepaymentDto;
import pl.madzierski.daniel.debt.model.RepaymentKind;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

interface MongoRepaymentRepository extends MongoRepository<MongoRepayment, UUID> {
    List<MongoRepayment> findAllByWalletIdInAndOwnerId(Collection<UUID> walletIds, UUID ownerId);

    @Query("{ walletId: { $in: ?0 }, ownerId: ?1, kind: ?2, date: { $gte: ?3, $lt: ?4 } }")
    List<MongoRepayment> findByKindInPeriod(Collection<UUID> walletIds, UUID ownerId, String kind, LocalDate from, LocalDate to);

    @Query("{ walletId: ?0, ownerId: ?1, transactionId: { $ne: null } }")
    List<MongoRepayment> findLinkedToTransactions(UUID walletId, UUID ownerId);
}

@Repository
@RequiredArgsConstructor
class RepaymentQueryRepositoryImpl implements RepaymentQueryRepository {

    private final MongoRepaymentRepository repository;

    @Override
    public List<RepaymentDto> findAllByWallets(Collection<UUID> walletIds, UUID ownerId) {
        return repository.findAllByWalletIdInAndOwnerId(walletIds, ownerId).stream().map(MongoRepayment::toDto).toList();
    }

    @Override
    public List<RepaymentDto> findPurchasesInPeriod(Collection<UUID> walletIds, UUID ownerId, LocalDate from, LocalDate to) {
        return repository.findByKindInPeriod(walletIds, ownerId, RepaymentKind.PURCHASE.name(), from, to).stream()
            .map(MongoRepayment::toDto)
            .toList();
    }

    @Override
    public Set<UUID> findLinkedTransactionIds(UUID walletId, UUID ownerId) {
        return repository.findLinkedToTransactions(walletId, ownerId).stream().map(MongoRepayment::transactionId).collect(Collectors.toSet());
    }
}
