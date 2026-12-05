package pl.madzierski.daniel.transaction;

import java.util.UUID;

public interface TransactionUsage {
    boolean isTransactionUsed(UUID transactionId);
}
