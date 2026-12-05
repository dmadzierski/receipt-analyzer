package pl.madzierski.daniel.debt;

import lombok.AllArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.debt.event.RepaymentDeleted;
import pl.madzierski.daniel.event.EventPublisher;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

interface SqlRepaymentRepository extends JpaRepository<SqlRepayment, UUID> {
    Optional<SqlRepayment> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("SELECT a.debtId, SUM(a.amount) FROM SqlRepayment r JOIN r.allocations a WHERE a.debtId IN (:debtIds) GROUP BY a.debtId")
    List<Object[]> sumAllocatedByDebtIds(Collection<UUID> debtIds);

    @Query("SELECT COUNT(r) > 0 FROM SqlRepayment r JOIN r.allocations a WHERE a.debtId = :debtId")
    boolean existsByDebtId(UUID debtId);

    boolean existsByTransactionId(UUID transactionId);

    boolean existsByPersonId(UUID personId);
}

@Repository
@AllArgsConstructor
class RepaymentRepositoryImpl implements RepaymentRepository {

    private final SqlRepaymentRepository repository;
    private final EventPublisher eventPublisher;

    @Override
    public Repayment save(Repayment repayment) {
        SqlRepayment saved = repository.save(SqlRepayment.fromRepayment(repayment));
        eventPublisher.publishLatest(saved.getId(), () -> DebtEventMapper.changed(saved.toRepayment()));
        return saved.toRepayment();
    }

    @Override
    public Optional<Repayment> findAccessible(UUID repaymentId, UserQuery user) {
        return repository.findByIdAndOwnerId(repaymentId, user.id()).map(SqlRepayment::toRepayment);
    }

    @Override
    public Map<UUID, BigDecimal> sumAllocatedByDebtIds(Collection<UUID> debtIds) {
        Map<UUID, BigDecimal> sums = new HashMap<>();
        if (debtIds.isEmpty()) return sums;
        repository.sumAllocatedByDebtIds(debtIds).forEach(row -> sums.put((UUID) row[0], (BigDecimal) row[1]));
        return sums;
    }

    @Override
    public boolean existsByTransactionId(UUID transactionId) {
        return repository.existsByTransactionId(transactionId);
    }

    @Override
    public boolean existsByDebtId(UUID debtId) {
        return repository.existsByDebtId(debtId);
    }

    @Override
    public boolean existsByPersonId(UUID personId) {
        return repository.existsByPersonId(personId);
    }

    @Override
    public void deleteById(UUID repaymentId) {
        repository.deleteById(repaymentId);
        eventPublisher.publish(new RepaymentDeleted(repaymentId));
    }
}
