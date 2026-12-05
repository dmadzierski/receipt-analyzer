package pl.madzierski.daniel.debt;

import lombok.AllArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.debt.event.DebtDeleted;
import pl.madzierski.daniel.event.EventPublisher;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SqlDebtRepository extends JpaRepository<SqlDebt, UUID> {
    Optional<SqlDebt> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<SqlDebt> findAllByIdInAndOwnerId(Collection<UUID> ids, UUID ownerId);

    @Query("SELECT COALESCE(SUM(d.amount), 0) FROM SqlDebt d WHERE d.transactionId = :transactionId")
    BigDecimal sumAmountByTransactionId(UUID transactionId);

    boolean existsByTransactionId(UUID transactionId);

    boolean existsByPersonId(UUID personId);
}

@Repository
@AllArgsConstructor
class DebtRepositoryImpl implements DebtRepository {

    private final SqlDebtRepository repository;
    private final EventPublisher eventPublisher;

    @Override
    public Debt save(Debt debt) {
        SqlDebt saved = repository.save(SqlDebt.fromDebt(debt));
        eventPublisher.publishLatest(saved.getId(), () -> DebtEventMapper.changed(saved.toDebt()));
        return saved.toDebt();
    }

    @Override
    public Optional<Debt> findAccessible(UUID debtId, UserQuery user) {
        return repository.findByIdAndOwnerId(debtId, user.id()).map(SqlDebt::toDebt);
    }

    @Override
    public List<Debt> findAllAccessible(Collection<UUID> debtIds, UserQuery user) {
        return repository.findAllByIdInAndOwnerId(debtIds, user.id()).stream().map(SqlDebt::toDebt).toList();
    }

    @Override
    public BigDecimal sumAmountByTransactionId(UUID transactionId) {
        return repository.sumAmountByTransactionId(transactionId);
    }

    @Override
    public boolean existsByTransactionId(UUID transactionId) {
        return repository.existsByTransactionId(transactionId);
    }

    @Override
    public boolean existsByPersonId(UUID personId) {
        return repository.existsByPersonId(personId);
    }

    @Override
    public void deleteById(UUID debtId) {
        repository.deleteById(debtId);
        eventPublisher.publish(new DebtDeleted(debtId));
    }
}
