package pl.madzierski.daniel.debt;

import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

interface RepaymentRepository {
    Repayment save(Repayment repayment);

    Optional<Repayment> findAccessible(UUID repaymentId, UserQuery user);

    Map<UUID, BigDecimal> sumAllocatedByDebtIds(Collection<UUID> debtIds);

    boolean existsByTransactionId(UUID transactionId);

    boolean existsByDebtId(UUID debtId);

    boolean existsByPersonId(UUID personId);

    void deleteById(UUID repaymentId);
}
