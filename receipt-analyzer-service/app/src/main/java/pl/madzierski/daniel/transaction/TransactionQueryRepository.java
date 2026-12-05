package pl.madzierski.daniel.transaction;

import pl.madzierski.daniel.transaction.model.BankTransactionDto;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TransactionQueryRepository {
    Collection<BankTransactionDto> findAllByWallet(UUID walletId, UUID ownerId, LocalDate from, LocalDate to);

    Collection<BankTransactionDto> findAllByWallets(Collection<UUID> walletIds, UUID ownerId, LocalDate from, LocalDate to);

    List<BankTransactionDto> findAllByIds(Collection<UUID> transactionIds, UUID ownerId);

    List<BankTransactionDto> findIncoming(UUID walletId, UUID ownerId);
}
