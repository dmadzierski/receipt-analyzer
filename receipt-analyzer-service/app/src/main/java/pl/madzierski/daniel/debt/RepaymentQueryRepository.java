package pl.madzierski.daniel.debt;

import pl.madzierski.daniel.debt.model.RepaymentDto;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface RepaymentQueryRepository {
    List<RepaymentDto> findAllByWallets(Collection<UUID> walletIds, UUID ownerId);

    List<RepaymentDto> findPurchasesInPeriod(Collection<UUID> walletIds, UUID ownerId, LocalDate from, LocalDate to);

    Set<UUID> findLinkedTransactionIds(UUID walletId, UUID ownerId);
}
