package pl.madzierski.daniel.debt;

import pl.madzierski.daniel.debt.model.DebtDto;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DebtQueryRepository {
    List<DebtDto> findAllByWallets(Collection<UUID> walletIds, UUID ownerId);

    List<DebtDto> findAllByTransactionIds(Collection<UUID> transactionIds, UUID ownerId);
}
