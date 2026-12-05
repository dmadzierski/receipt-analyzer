package pl.madzierski.daniel.debt;

import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

interface DebtRepository {
    Debt save(Debt debt);

    Optional<Debt> findAccessible(UUID debtId, UserQuery user);

    BigDecimal sumAmountByTransactionId(UUID transactionId);

    boolean existsByTransactionId(UUID transactionId);

    boolean existsByPersonId(UUID personId);

    void deleteById(UUID debtId);
}
