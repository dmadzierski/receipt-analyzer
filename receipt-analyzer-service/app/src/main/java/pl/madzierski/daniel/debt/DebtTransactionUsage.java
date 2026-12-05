package pl.madzierski.daniel.debt;

import lombok.AllArgsConstructor;
import pl.madzierski.daniel.transaction.TransactionUsage;

import java.util.UUID;

@AllArgsConstructor
class DebtTransactionUsage implements TransactionUsage {

    private final DebtRepository debtRepository;

    @Override
    public boolean isTransactionUsed(UUID transactionId) {
        return debtRepository.existsByTransactionId(transactionId);
    }
}
